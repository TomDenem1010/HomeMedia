package com.home.media.video.service;

import com.home.media.common.exception.InvalidMediaArgumentException;
import com.home.media.video.dto.VideoImportRequest;
import com.home.media.video.dto.VideoImportResponse;
import com.home.media.video.entity.VideoActor;
import com.home.media.video.entity.VideoParentFolder;
import com.home.media.video.entity.Video;
import com.home.media.video.repository.VideoActorRepository;
import com.home.media.video.repository.VideoParentFolderRepository;
import com.home.media.video.repository.VideoRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class VideoImportService {

    private final VideoActorRepository actors;
    private final VideoParentFolderRepository folders;
    private final VideoRepository videos;
    private final TransactionTemplate transactions;

    public VideoImportResponse importVideos(VideoImportRequest request) {
        List<Path> files = scan(request.path());
        return store(files);
    }

    private List<Path> scan(String input) {
        String value = input == null ? "" : input.strip();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }

        try {
            Path root = Path.of(value);
            String location = root.toString();
            if (!root.isAbsolute() || location.startsWith("\\\\?\\") || location.startsWith("\\\\.\\")
                    || !Files.isDirectory(root)) {
                throw new InvalidMediaArgumentException("Enter an accessible absolute folder path.");
            }

            try (var paths = Files.find(root.toRealPath(), Integer.MAX_VALUE,
                    (path, attributes) -> attributes.isRegularFile()
                            && VideoFileFormat.supports(path.getFileName().toString()))) {
                return paths.toList();
            }
        } catch (IOException | UncheckedIOException | InvalidPathException | SecurityException exception) {
            throw new InvalidMediaArgumentException("The selected folder could not be scanned.");
        }
    }

    private VideoImportResponse store(List<Path> files) {
        return transactions.execute(status -> {
            videos.deactivateAll();
            actors.deactivateAll();
            folders.deactivateAll();
            Map<Path, VideoParentFolder> foldersByPath = new HashMap<>();
            Map<String, VideoActor> actorsByName = new HashMap<>();
            int imported = 0;

            for (Path file : files) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    throw new InvalidMediaArgumentException("A video became unavailable during import.");
                }
                VideoParentFolder folder = foldersByPath.computeIfAbsent(file.getParent(), this::findOrCreateFolder);
                String fileName = file.getFileName().toString();
                var existing = videos.findByParentFolderIdAndFileName(folder.getId(), fileName);
                if (existing.isPresent()) {
                    Video video = existing.get();
                    video.activate();
                    video.getActors().forEach(VideoActor::activate);
                    continue;
                }

                String stem = fileName.substring(0, fileName.lastIndexOf('.'));
                String[] parts = stem.split(" - ", 2);
                String name = parts[parts.length - 1].strip();
                if (name.isEmpty()) {
                    name = stem;
                }
                var videoActors = new LinkedHashSet<VideoActor>();
                if (parts.length == 2) {
                    videoActors = Arrays.stream(parts[0].split(" & "))
                            .map(String::strip)
                            .filter(actor -> !actor.isEmpty())
                            .map(actor -> actorsByName.computeIfAbsent(actor, this::findOrCreateActor))
                            .collect(Collectors.toCollection(LinkedHashSet::new));
                }
                videos.save(new Video(name, fileName, folder, videoActors));
                imported++;
            }
            return new VideoImportResponse(imported, files.size() - imported);
        });
    }

    private VideoParentFolder findOrCreateFolder(Path path) {
        String name = path.getFileName() == null ? path.toString() : path.getFileName().toString();
        var candidate = new VideoParentFolder(name, path.toString());
        return folders.findByFullPathKey(candidate.getFullPathKey()).map(existing -> {
            if (!existing.getFullPath().equals(candidate.getFullPath())) {
                throw new InvalidMediaArgumentException("The selected folder path conflicts with a catalogued path.");
            }
            existing.activate();
            return existing;
        }).orElseGet(() -> folders.save(candidate));
    }

    private VideoActor findOrCreateActor(String name) {
        return actors.findByName(name).map(existing -> {
            existing.activate();
            return existing;
        }).orElseGet(() -> actors.save(new VideoActor(name)));
    }
}
