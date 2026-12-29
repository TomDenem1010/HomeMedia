package com.home.media.difference.model;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DirectorySnapshotTest {
    private ArrayList<FileMetadata> files;
    private HashSet<String> folders;
    private ArrayList<ScanIssue> issues;
    private DirectorySnapshot snapshot;

    @BeforeEach
    void setUp() {
        files = new ArrayList<>(List.of(new FileMetadata("a", 2, "f", "f/a")));
        folders = new HashSet<>(Set.of("f"));
        issues = new ArrayList<>(List.of(new ScanIssue("f", "Error")));
        snapshot = new DirectorySnapshot(files, folders, 4, issues);
    }

    @Test
    void copiesAllMutableInputs() {
        files.clear();
        folders.clear();
        issues.clear();
        assertEquals(1, snapshot.files().size());
        assertEquals(Set.of("f"), snapshot.folderNames());
        assertEquals(1, snapshot.issues().size());
        assertEquals(4, snapshot.excludedFileCount());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.files().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.folderNames().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.issues().clear());
    }
}