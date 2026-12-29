package com.home.media.difference.service;

import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LocationScannerTest {
    private Class<LocationScanner> scannerType;

    @BeforeEach
    void setUp() throws Exception {
        scannerType = LocationScanner.class;
    }

    @Test
    void exposesSnapshotContractAndCheckedIoFailure() throws Exception {
        var scan = scannerType.getMethod("scan", String.class, FolderFilter.class);
        assertEquals(DirectorySnapshot.class, scan.getReturnType());
        assertArrayEquals(new Class<?>[]{IOException.class}, scan.getExceptionTypes());
        assertEquals(boolean.class, scannerType.getMethod("supports", String.class).getReturnType());
    }
}