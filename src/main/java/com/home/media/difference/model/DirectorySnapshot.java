package com.home.media.difference.model;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;

import java.util.List;
import java.util.Set;

public record DirectorySnapshot(List<FileMetadata> files, Set<String> folderNames,
                                long excludedFileCount, List<ScanIssue> issues) {

    public DirectorySnapshot {
        files = List.copyOf(files);
        folderNames = Set.copyOf(folderNames);
        issues = List.copyOf(issues);
    }
}
