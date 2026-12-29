package com.home.media.difference.service.filesystem;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.SnapshotCollector;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static java.nio.file.FileVisitResult.CONTINUE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DirectoryScanVisitorTest {
    private Path root;
    private SnapshotCollector collector;
    private DirectoryScanVisitor visitor;
    private BasicFileAttributes attributes;

    @BeforeEach
    void setUp() {
        root = Path.of("root");
        collector = new SnapshotCollector(FolderFilter.matching(Set.of("movies")));
        visitor = new DirectoryScanVisitor(root, collector);
        attributes = mock(BasicFileAttributes.class);
    }

    @Test
    void alwaysDescendsAndCollectsOnlyIncludedRegularFiles() throws Exception {
        when(attributes.isRegularFile()).thenReturn(true);
        when(attributes.size()).thenReturn(123L);
        assertEquals(CONTINUE, visitor.preVisitDirectory(root.resolve("Other"), attributes));
        visitor.visitFile(root.resolve("Other/a"), attributes);
        visitor.preVisitDirectory(root.resolve("Movies"), attributes);
        visitor.visitFile(root.resolve("Movies/a"), attributes);
        var snapshot = collector.toSnapshot();
        assertEquals(Set.of("movies", "other"), snapshot.folderNames());
        assertEquals(1, snapshot.excludedFileCount());
        assertEquals(123, snapshot.files().getFirst().size());
        assertEquals("Movies", snapshot.files().getFirst().folder());
    }

    @Test
    void recordsNonRegularEntriesInsteadOfFollowingThem() throws Exception {
        var collector = new SnapshotCollector(FolderFilter.all());
        new DirectoryScanVisitor(root, collector).visitFile(root.resolve("link"), attributes);
        assertTrue(collector.toSnapshot().files().isEmpty());
        assertTrue(collector.toSnapshot().issues().getFirst().message().contains("not followed"));
    }

    @Test
    void propagatesRootFailureAndMapsOtherFailures() throws Exception {
        var collector = new SnapshotCollector(FolderFilter.all());
        var visitor = new DirectoryScanVisitor(root, collector);
        var denied = new AccessDeniedException("root");
        assertSame(denied, assertThrows(LocationScanException.class, () -> visitor.visitFileFailed(root, denied)).getCause());
        visitor.visitFileFailed(root.resolve("a"), denied);
        visitor.visitFileFailed(root.resolve("b"), new NoSuchFileException("b"));
        visitor.postVisitDirectory(root, new IOException("internal"));
        visitor.postVisitDirectory(root, null);
        var issues = collector.toSnapshot().issues();
        assertEquals(3, issues.size());
        assertTrue(issues.get(0).message().contains("Access denied"));
        assertTrue(issues.get(1).message().contains("disappeared"));
        assertTrue(issues.get(2).message().contains("incomplete"));
    }
    @Test
    void interruptedComparisonStopsEveryTraversalCallback() {
        try {
            Thread.currentThread().interrupt();
            assertThrows(LocationScanException.class, () -> visitor.preVisitDirectory(root, attributes));
            assertThrows(LocationScanException.class, () -> visitor.visitFile(root.resolve("file"), attributes));
            assertThrows(LocationScanException.class, () -> visitor.visitFileFailed(root, new IOException("failure")));
            assertThrows(LocationScanException.class, () -> visitor.postVisitDirectory(root, null));
            assertTrue(collector.toSnapshot().files().isEmpty());
            assertTrue(collector.toSnapshot().folderNames().isEmpty());
        } finally {
            Thread.interrupted();
        }
    }}