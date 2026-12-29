package com.home.media.difference.service;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.FolderFilter;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Files;
import java.nio.file.FileVisitor;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class DirectoryScannerTest {
    private DirectoryScanner scanner;
    private MockedStatic<Files> files;
    private BasicFileAttributes attributes;

    @BeforeEach
    void setUp() {
        scanner = new DirectoryScanner();
        attributes = mock(BasicFileAttributes.class);
        files = mockStatic(Files.class);
    }

    @Test
    void recognizesHostAbsolutePathsAndRejectsRelativeAndInvalidPaths() {
        assertTrue(scanner.supports(Path.of("").toAbsolutePath().toString()));
        assertFalse(scanner.supports("relative/folder"));
        assertFalse(scanner.supports("invalid\u0000path"));
        assertTrue(scanner.accessFailureMessage().contains("read access"));
    }

    @Test
    void delegatesTraversalToVisitorAndReturnsSnapshot() throws Exception {
        var root = Path.of("fixture").toAbsolutePath();
        when(attributes.isDirectory()).thenReturn(true);
        files.when(() -> Files.readAttributes(root, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)).thenReturn(attributes);
        files.when(() -> Files.walkFileTree(eq(root), ArgumentMatchers.<FileVisitor<? super Path>>any())).thenAnswer((invocation) -> {
            FileVisitor<Path> visitor = invocation.getArgument(1);
            visitor.preVisitDirectory(root, attributes);
            return root;
        });
        var snapshot = scanner.scan(root.toString(), FolderFilter.all());
        assertEquals(1, snapshot.folderNames().size());
        assertTrue(snapshot.files().isEmpty());
    }

    @Test
    void rejectsFileRootAndPropagatesIoFailure() throws Exception {
        var root = Path.of("fixture").toAbsolutePath();
        files.when(() -> Files.readAttributes(root, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)).thenReturn(attributes);
        assertEquals("The path is not a directory.", assertThrows(LocationScanException.class, () -> scanner.scan(root.toString(), FolderFilter.all())).getMessage());
        files.when(() -> Files.readAttributes(root, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)).thenThrow(new NoSuchFileException("missing"));
        assertThrows(NoSuchFileException.class, () -> scanner.scan(root.toString(), FolderFilter.all()));
    }

    @AfterEach
    void tearDown() {
        files.close();
    }
}