package com.home.media.difference.service.phone;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.SnapshotCollector;
import com.home.media.difference.windows.WindowsAutomation;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PhoneDirectoryReaderTest {
    private PhoneFolderResolver resolver;
    private PhoneFileReader fileReader;
    private PhoneDirectoryReader reader;
    private String location;
    private MockedConstruction<WindowsAutomation> construction;
    private Dispatch root;
    private Dispatch items;
    private Dispatch file;
    private Dispatch folderEntry;
    private Dispatch child;
    private Dispatch childItems;

    @BeforeEach
    void setUp() {
        resolver = mock(PhoneFolderResolver.class);
        fileReader = mock(PhoneFileReader.class);
        reader = new PhoneDirectoryReader(resolver, fileReader);
        location = "This PC\\Phone\\Storage";
        root = mock(Dispatch.class);
        items = mock(Dispatch.class);
        file = mock(Dispatch.class);
        folderEntry = mock(Dispatch.class);
        child = mock(Dispatch.class);
        childItems = mock(Dispatch.class);
        construction = mockConstruction(WindowsAutomation.class);
    }

    @Test
    void scansIncludedFilesAndReleasesAllHandles() throws Exception {
        when(root.callObject("Items")).thenReturn(items);
        when(items.intProperty("Count")).thenReturn(1);
        when(items.callObject("Item", 0)).thenReturn(file);
        when(file.stringProperty("Name")).thenReturn("a");
        doAnswer((invocation) -> {
            SnapshotCollector snapshot = invocation.getArgument(2);
            snapshot.addFile(new FileMetadata("a", 1, "Storage", location + "\\a"));
            return null;
        }).when(fileReader).read(eq(file), any(), any());
        when(resolver.resolve(any(), any())).thenReturn(root);
        var snapshot = reader.scan(location, FolderFilter.all());
        assertEquals(1, snapshot.files().size());
        assertEquals(Set.of("storage"), snapshot.folderNames());
        assertTrue(snapshot.issues().isEmpty());
        verify(root, times(2)).close();
        verify(items).close();
        verify(file).close();
        verify(construction.constructed().getFirst()).close();
    }

    @Test
    void descendsThroughExcludedFoldersAndCountsExcludedFiles() throws Exception {
        when(resolver.resolve(any(), any())).thenReturn(root);
        when(root.callObject("Items")).thenReturn(items);
        when(items.intProperty("Count")).thenReturn(2);
        when(items.callObject("Item", 0)).thenReturn(file);
        when(items.callObject("Item", 1)).thenReturn(folderEntry);
        when(folderEntry.stringProperty("Name")).thenReturn("Movies");
        when(folderEntry.booleanProperty("IsFolder")).thenReturn(true);
        when(folderEntry.objectProperty("GetFolder")).thenReturn(child);
        when(child.callObject("Items")).thenReturn(childItems);
        var snapshot = reader.scan(location, FolderFilter.matching(Set.of("movies")));
        assertEquals(1, snapshot.excludedFileCount());
        assertEquals(Set.of("storage", "movies"), snapshot.folderNames());
        verify(child).close();
        verifyNoInteractions(fileReader);
        assertEquals(1, construction.constructed().size());
    }

    @Test
    void recordsUnavailableEntriesAndIncompleteFolder() throws Exception {
        when(resolver.resolve(any(), any())).thenReturn(root);
        when(root.callObject("Items")).thenReturn(items);
        when(items.intProperty("Count")).thenReturn(2);
        when(items.callObject("Item", 1)).thenThrow(new IOException("disconnected"));
        var snapshot = reader.scan(location, FolderFilter.all());
        assertEquals(2, snapshot.issues().size());
        assertTrue(snapshot.issues().getFirst().message().contains("unavailable"));
        assertEquals(1, construction.constructed().size());
    }

    @Test
    void recordsFolderFailureAndFinalAvailabilityFailure() throws Exception {
        when(resolver.resolve(any(), any())).thenReturn(root).thenThrow(new IOException("disconnected"));
        var snapshot = reader.scan(location, FolderFilter.all());
        assertEquals(2, snapshot.issues().size());
        assertTrue(snapshot.issues().getLast().message().contains("became unavailable"));
        verify(construction.constructed().getFirst()).close();
    }

    @Test
    void rejectsInvalidPathWithoutCreatingNativeSession() {
        assertThrows(IOException.class, () -> reader.scan("This PC", FolderFilter.all()));
        assertTrue(construction.constructed().isEmpty());
    }

    @Test
    void interruptionAbortsTraversalAndClosesNativeSession() throws Exception {
        when(resolver.resolve(any(), any())).thenReturn(root);
        try {
            Thread.currentThread().interrupt();
            assertThrows(IOException.class, () -> reader.scan(location, FolderFilter.all()));
            verify(construction.constructed().getFirst()).close();
        } finally {
            Thread.interrupted();
        }
    }

    @AfterEach
    void tearDown() {
        construction.close();
    }
}