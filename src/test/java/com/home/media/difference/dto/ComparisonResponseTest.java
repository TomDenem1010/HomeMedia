package com.home.media.difference.dto;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComparisonResponseTest {
    private ComparisonResponse response;

    @BeforeEach
    void setUp() throws Exception {
        response = response(List.of(), List.of(), List.of());
    }

    @Test
    void onlyReportsMatchingWhenCompleteAndBothSidesEmpty() {
        assertTrue(response.matching());
        var file = new FileMetadata("a", 1, "folder", "root/a");
        assertFalse(response(List.of(file), List.of(), List.of()).matching());
        assertFalse(response(List.of(), List.of(file), List.of()).matching());
        var incomplete = response(List.of(), List.of(), List.of(new ScanIssue("root", "Error")));
        assertFalse(incomplete.complete());
        assertFalse(incomplete.matching());
    }

    @Test
    void copiesAllLists() {
        var files = new ArrayList<>(List.of(new FileMetadata("a", 1, "f", "f/a")));
        var issues = new ArrayList<>(List.of(new ScanIssue("f", "Error")));
        var result = response(files, files, issues);
        files.clear();
        issues.clear();
        assertEquals(1, result.onlyInFirst().size());
        assertEquals(1, result.onlyInSecond().size());
        assertEquals(1, result.issues().size());
        assertThrows(UnsupportedOperationException.class, () -> result.onlyInFirst().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.onlyInSecond().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.issues().clear());
    }

    private ComparisonResponse response(List<FileMetadata> first, List<FileMetadata> second, List<ScanIssue> issues) {
        return new ComparisonResponse("first", "second", 1, 2, 3, first, second, issues);
    }
}