package com.home.media.difference.service.filesystem;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.service.SnapshotCollector;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.FileVisitResult;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import lombok.RequiredArgsConstructor;

import static java.nio.file.FileVisitResult.CONTINUE;

@RequiredArgsConstructor
public final class DirectoryScanVisitor extends SimpleFileVisitor<Path> {

    private final Path root;
    private final SnapshotCollector snapshot;

    @Override
    public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) throws IOException {
        checkInterrupted();
        snapshot.addFolder(folderName(directory));
        return CONTINUE;
    }

    @Override
    public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
        checkInterrupted();
        String folder = folderName(file.getParent());
        if (!snapshot.includesFolder(folder)) {
            snapshot.excludeFile();
        } else if (attributes.isRegularFile()) {
            snapshot.addFile(new FileMetadata(file.getFileName().toString(), attributes.size(), folder, file.toString()));
        } else {
            snapshot.addIssue(file.toString(), "Symbolic links and other non-regular entries are not followed.");
        }
        return CONTINUE;
    }

    @Override
    public FileVisitResult visitFileFailed(Path file, IOException exception) throws IOException {
        checkInterrupted();
        if (file.equals(root)) {
            throw new LocationScanException("The selected directory could not be read.", exception);
        }
        snapshot.addIssue(file.toString(), failureMessage(exception));
        return CONTINUE;
    }

    @Override
    public FileVisitResult postVisitDirectory(Path directory, IOException exception) throws IOException {
        checkInterrupted();
        if (exception != null) {
            snapshot.addIssue(directory.toString(), failureMessage(exception));
        }
        return CONTINUE;
    }

    private void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) {
            throw new LocationScanException("The comparison was interrupted.");
        }
    }

    private String folderName(Path directory) {
        if (directory.getFileName() != null) {
            return directory.getFileName().toString();
        }
        String rootName = directory.toString();
        while (rootName.endsWith("\\")) {
            rootName = rootName.substring(0, rootName.length() - 1);
        }
        return rootName.substring(rootName.lastIndexOf('\\') + 1);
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
