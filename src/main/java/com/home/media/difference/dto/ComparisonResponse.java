package com.home.media.difference.dto;

import java.util.List;

public record ComparisonResponse(
        String firstPath,
        String secondPath,
        long firstFileCount,
        long secondFileCount,
        long excludedSecondFileCount,
        List<FileMetadata> onlyInFirst,
        List<FileMetadata> onlyInSecond,
        List<ScanIssue> issues) {

    public ComparisonResponse {
        onlyInFirst = List.copyOf(onlyInFirst);
        onlyInSecond = List.copyOf(onlyInSecond);
        issues = List.copyOf(issues);
    }

    public boolean complete() {
        return issues.isEmpty();
    }

    public boolean matching() {
        return complete() && onlyInFirst.isEmpty() && onlyInSecond.isEmpty();
    }
}
