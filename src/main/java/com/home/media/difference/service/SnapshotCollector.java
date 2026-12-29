package com.home.media.difference.service;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;
import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;

@RequiredArgsConstructor
public final class SnapshotCollector {

    private final FolderFilter filter;
    private final ArrayList<FileMetadata> files = new ArrayList<>();
    private final HashSet<String> folderNames = new HashSet<>();
    private final ArrayList<ScanIssue> issues = new ArrayList<>();
    private long excludedFileCount;

    public void addFolder(String name) {
        folderNames.add(name.toLowerCase(Locale.ROOT));
    }

    public boolean includesFolder(String name) {
        return filter.includes(name.toLowerCase(Locale.ROOT));
    }

    public void addFile(FileMetadata file) {
        files.add(file);
    }

    public void excludeFile() {
        excludedFileCount++;
    }

    public void addIssue(String path, String message) {
        issues.add(new ScanIssue(path, message));
    }

    public DirectorySnapshot toSnapshot() {
        return new DirectorySnapshot(files, folderNames, excludedFileCount, issues);
    }
}
