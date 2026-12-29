package com.home.media.difference.service;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;
import com.home.media.difference.model.FolderFilter;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotCollectorTest {
    private SnapshotCollector collector;

    @BeforeEach
    void setUp() {
        collector = new SnapshotCollector(FolderFilter.matching(Set.of("movies")));
    }

    @Test
    void normalizesFoldersAndProducesIndependentSnapshots() {
        collector.addFolder("Movies");
        collector.addFolder("MOVIES");
        collector.addFile(new FileMetadata("a", 1, "Movies", "Movies/a"));
        collector.excludeFile();
        collector.addIssue("root", "Error");
        var first = collector.toSnapshot();
        collector.addFolder("Other");
        collector.excludeFile();
        assertTrue(collector.includesFolder("MOVIES"));
        assertFalse(collector.includesFolder("other"));
        assertEquals(Set.of("movies"), first.folderNames());
        assertEquals(1, first.files().size());
        assertEquals(1, first.excludedFileCount());
        assertEquals(List.of(new ScanIssue("root", "Error")), first.issues());
    }
}