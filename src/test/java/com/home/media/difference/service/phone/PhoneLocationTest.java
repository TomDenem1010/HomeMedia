package com.home.media.difference.service.phone;

import com.home.media.difference.exception.LocationScanException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneLocationTest {
    private PhoneLocation location;
    private ArrayList<String> parts;

    @BeforeEach
    void setUp() throws Exception {
        location = PhoneLocation.parse("This PC\\Phone\\Storage\\Movies");
        parts = new ArrayList<>(List.of("This PC", "Phone", "Storage"));
    }

    @Test
    void recognizesBothWindowsExplorerPrefixesCaseInsensitively() {
        assertTrue(PhoneLocation.matches("this pc\\Phone\\Storage"));
        assertTrue(PhoneLocation.matches("Ez a g\u00e9p\\Phone\\Storage"));
        assertFalse(PhoneLocation.matches("C:\\files"));
    }

    @Test
    void parsesPartsAndRejectsIncompleteDevicePaths() throws Exception {
        assertEquals("Movies", location.folderName());
        assertEquals(List.of("This PC", "Phone", "Storage", "Movies"), location.parts());
        assertThrows(LocationScanException.class, () -> PhoneLocation.parse("This PC\\Phone"));
        assertThrows(UnsupportedOperationException.class, () -> location.parts().clear());
    }

    @Test
    void copiesParts() {
        var location = new PhoneLocation("path", parts);
        parts.clear();
        assertEquals("Storage", location.folderName());
    }
}