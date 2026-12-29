package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import jakarta.validation.Valid;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
public class DifferenceService {

    private static final Comparator<FileMetadata> FILE_ORDER = Comparator
            .comparing(FileMetadata::folder, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(FileMetadata::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparingLong(FileMetadata::size)
            .thenComparing(FileMetadata::fullPath, String.CASE_INSENSITIVE_ORDER);

    private final List<LocationScanner> locationScanners;
    private final ComparisonExecutor comparisonExecutor;
    private final PathSuggestionService pathSuggestionService;

    public ComparisonResponse compare(@Valid ComparisonRequest request) {
        return comparisonExecutor.execute(() -> compareLocations(request));
    }

    private ComparisonResponse compareLocations(ComparisonRequest request) {
        pathSuggestionService.remember(request);
        String firstPath = locationPath(request.firstPath(), "firstPath");
        String secondPath = locationPath(request.secondPath(), "secondPath");
        DirectorySnapshot first = scan(firstPath, FolderFilter.all(), "firstPath");
        DirectorySnapshot second = scan(secondPath, FolderFilter.matching(first.folderNames()), "secondPath");

        Set<FileIdentity> firstIdentities = identities(first.files());
        Set<FileIdentity> secondIdentities = identities(second.files());
        var issues = new ArrayList<ScanIssue>(first.issues());
        issues.addAll(second.issues());

        return new ComparisonResponse(firstPath, secondPath,
                first.files().size(), second.files().size(), second.excludedFileCount(),
                missingFiles(first.files(), secondIdentities), missingFiles(second.files(), firstIdentities), issues);
    }

    private String locationPath(String value, String field) {
        String input = value.strip();
        if (input.length() >= 2 && input.startsWith("\"") && input.endsWith("\"")) {
            input = input.substring(1, input.length() - 1);
        }
        if (File.separatorChar != '\\') {
            throw new ComparisonException(field, "Windows locations require Media to run on Windows.");
        }
        input = input.replace('/', '\\');
        String location = input;
        if (location.startsWith("\\\\?\\") || location.startsWith("\\\\.\\")
                || locationScanners.stream().noneMatch(scanner -> scanner.supports(location))) {
            throw invalidPath(field);
        }
        return location;
    }

    private ComparisonException invalidPath(String field) {
        return new ComparisonException(field,
                "Enter a local path, a network share, or a phone location starting with This PC or Ez a g\u00e9p.");
    }

    private DirectorySnapshot scan(String location, FolderFilter filter, String field) {
        var scanner = locationScanners.stream().filter(candidate -> candidate.supports(location))
                .findFirst().orElseThrow(() -> invalidPath(field));
        try {
            return scanner.scan(location, filter);
        } catch (IOException | LocationScanException | SecurityException exception) {
            throw new ComparisonException(field, scanner.accessFailureMessage(), exception);
        }
    }

    private Set<FileIdentity> identities(List<FileMetadata> files) {
        return files.stream().map(FileIdentity::of).collect(Collectors.toSet());
    }

    private List<FileMetadata> missingFiles(List<FileMetadata> files, Set<FileIdentity> otherIdentities) {
        return files.stream().filter(file -> !otherIdentities.contains(FileIdentity.of(file)))
                .sorted(FILE_ORDER).toList();
    }

    private record FileIdentity(String folder, String name, long size) {

        private static FileIdentity of(FileMetadata file) {
            return new FileIdentity(file.folder().toLowerCase(Locale.ROOT), file.name().toLowerCase(Locale.ROOT), file.size());
        }
    }
}
