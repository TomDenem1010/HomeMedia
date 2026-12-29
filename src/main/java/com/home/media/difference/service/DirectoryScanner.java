package com.home.media.difference.service;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.filesystem.DirectoryScanVisitor;
import java.io.IOException;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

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
        requireDirectory(root);
        var snapshot = new SnapshotCollector(filter);
        Files.walkFileTree(root, new DirectoryScanVisitor(root, snapshot));
        return snapshot.toSnapshot();
    }

    private void requireDirectory(Path root) throws IOException {
        var attributes = Files.readAttributes(root, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!attributes.isDirectory()) {
            throw new LocationScanException("The path is not a directory.");
        }
    }
}
