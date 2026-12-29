package com.home.media.difference.service;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.phone.PhoneDirectoryReader;
import com.home.media.difference.service.phone.PhoneScanExecutor;
import java.util.concurrent.Callable;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PortableDeviceScannerTest {
    private PhoneScanExecutor executor;
    private PhoneDirectoryReader reader;
    private PortableDeviceScanner scanner;

    @BeforeEach
    void setUp() throws Exception {
        executor = mock(PhoneScanExecutor.class);
        reader = mock(PhoneDirectoryReader.class);
        scanner = new PortableDeviceScanner(executor, reader);
    }

    @Test
    void recognizesPhoneLocationAndProvidesAccessGuidance() {
        assertTrue(scanner.supports("This PC\\Phone\\Storage"));
        assertFalse(scanner.supports("relative"));
        assertTrue(scanner.accessFailureMessage().contains("MTP"));
    }

    @Test
    @ResourceLock("java.lang.System.properties")
    void dispatchesScanOnSupportedPlatformAndRejectsOtherPlatforms() throws Exception {
        var snapshot = new DirectorySnapshot(List.of(), Set.of(), 0, List.of());
        when(reader.scan("location", FolderFilter.all())).thenReturn(snapshot);
        when(executor.execute(any())).thenAnswer((invocation) -> {
            Callable<DirectorySnapshot> operation = invocation.getArgument(0);
            return operation.call();
        });
        String original = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Windows");
            assertSame(snapshot, scanner.scan("location", FolderFilter.all()));
            System.setProperty("os.name", "Linux");
            assertThrows(LocationScanException.class, () -> scanner.scan("location", FolderFilter.all()));
            verify(executor, times(1)).execute(any());
        } finally {
            System.setProperty("os.name", original);
        }
    }
}