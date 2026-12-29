package com.home.media.difference.service.phone;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.SnapshotCollector;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PhoneFileReaderTest {
    private Dispatch entry;
    private PhoneFolder folder;
    private PhoneFileReader reader;

    @BeforeEach
    void setUp() {
        entry = mock(Dispatch.class);
        folder = new PhoneFolder(mock(Dispatch.class), "Movies", "phone\\Movies");
        reader = new PhoneFileReader();
    }

    @Test
    void readsExactLongSizeAndExtendedFilename() throws Exception {
        when(entry.call("ExtendedProperty", "System.FileName")).thenReturn("movie.mkv");
        when(entry.call("ExtendedProperty", "System.Size")).thenReturn(3000000001L);
        var collector = new SnapshotCollector(FolderFilter.all());
        reader.read(entry, folder, collector);
        var file = collector.toSnapshot().files().getFirst();
        assertEquals("movie.mkv", file.name());
        assertEquals(3000000001L, file.size());
        assertEquals("phone\\Movies\\movie.mkv", file.fullPath());
    }

    @Test
    void fallsBackToNameIfExtendedPropertyIsUnavailable() throws Exception {
        when(entry.call("ExtendedProperty", "System.FileName")).thenThrow(new LocationScanException("unsupported"));
        when(entry.stringProperty("Name")).thenReturn("fallback.mkv");
        when(entry.call("ExtendedProperty", "System.Size")).thenReturn(0);
        var collector = new SnapshotCollector(FolderFilter.all());
        reader.read(entry, folder, collector);
        assertEquals("fallback.mkv", collector.toSnapshot().files().getFirst().name());
        assertEquals(0, collector.toSnapshot().files().getFirst().size());
    }

    @Test
    void excludesUnknownNegativeAndMalformedSizesWithIssue() throws Exception {
        when(entry.stringProperty("Name")).thenReturn("file");
        for (Object value : new Object[]{null, -1L, "not-a-size"}) {
            when(entry.call("ExtendedProperty", "System.Size")).thenReturn(value);
            var collector = new SnapshotCollector(FolderFilter.all());
            reader.read(entry, folder, collector);
            assertTrue(collector.toSnapshot().files().isEmpty());
            assertEquals(1, collector.toSnapshot().issues().size());
        }
    }
}