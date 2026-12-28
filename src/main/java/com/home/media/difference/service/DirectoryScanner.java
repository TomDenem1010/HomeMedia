package com.home.media.difference.service;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;
import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;

@Component
public class DirectoryScanner implements LocationScanner {

    @Override
    public boolean supports(String location) {
        try {
            return Path.of(location).isAbsolute();
        } catch (InvalidPathException exception) {
            return false;
        }
    }

    @Override
    public String accessFailureMessage() {
        return "Cannot scan this location. Check that the folder exists and the Windows account running Media has read access.";
    }

    @Override
    public DirectorySnapshot scan(String location, FolderFilter filter) throws IOException {
        Path root = Path.of(location).normalize();
        var rootAttributes = Files.readAttributes(root, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!rootAttributes.isDirectory()) {
            throw new IOException("The path is not a directory.");
        }

        var files = new ArrayList<FileMetadata>();
        var folders = new HashSet<String>();
        var issues = new ArrayList<ScanIssue>();

        var visitor = new SimpleFileVisitor<Path>() {
            private long excludedFileCount;

            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                folders.add(folderName(directory).toLowerCase(Locale.ROOT));
                // Always descend: an unmatched directory can contain a matching subdirectory.
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                String folder = folderName(file.getParent());
                if (!filter.includes(folder.toLowerCase(Locale.ROOT))) {
                    excludedFileCount++;
                } else if (attributes.isRegularFile()) {
                    files.add(new FileMetadata(file.getFileName().toString(), attributes.size(), folder, file.toString()));
                } else {
                    issues.add(new ScanIssue(file.toString(), "Symbolic links and other non-regular entries are not followed."));
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exception) throws IOException {
                if (file.equals(root)) {
                    throw exception;
                }
                issues.add(new ScanIssue(file.toString(), failureMessage(exception)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException exception) {
                if (exception != null) {
                    issues.add(new ScanIssue(directory.toString(), failureMessage(exception)));
                }
                return FileVisitResult.CONTINUE;
            }
        };

        Files.walkFileTree(root, visitor);
        return new DirectorySnapshot(files, folders, visitor.excludedFileCount, issues);
    }

    private String folderName(Path directory) {
        if (directory.getFileName() != null) {
            return directory.getFileName().toString();
        }
        // A UNC share root has no fileName; use its share name as the immediate folder.
        String root = directory.toString();
        while (root.endsWith("\\")) {
            root = root.substring(0, root.length() - 1);
        }
        return root.substring(root.lastIndexOf('\\') + 1);
    }

    private String failureMessage(IOException exception) {
        if (exception instanceof AccessDeniedException) {
            return "Access denied. This location could not be fully scanned.";
        }
        if (exception instanceof NoSuchFileException) {
            return "This file or folder disappeared during the scan.";
        }
        return "This location could not be read. The comparison is incomplete.";
    }
}
