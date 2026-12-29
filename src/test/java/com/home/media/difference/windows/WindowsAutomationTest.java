package com.home.media.difference.windows;

import com.home.media.difference.exception.LocationScanException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ResourceLock("java.lang.System.properties")
class WindowsAutomationTest {
    private String originalPlatform;

    @BeforeEach
    void setUp() {
        originalPlatform = System.getProperty("os.name");
        System.setProperty("os.name", "Linux");
    }

    @AfterEach
    void tearDown() {
        System.setProperty("os.name", originalPlatform);
    }

    @Test
    void rejectsUnsupportedPlatformWithoutLoadingDlls() {
        var failure = assertThrows(LocationScanException.class, WindowsAutomation::new);
        assertEquals("Phone scanning requires 64-bit Windows.", failure.getMessage());
    }
}