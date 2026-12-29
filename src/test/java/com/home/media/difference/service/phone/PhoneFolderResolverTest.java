package com.home.media.difference.service.phone;

import com.home.media.difference.windows.WindowsAutomation;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PhoneFolderResolverTest {
    private WindowsAutomation windows;
    private PhoneFolderResolver resolver;
    private Dispatch computer;
    private Dispatch device;
    private Dispatch storage;
    private Dispatch computerItems;
    private Dispatch deviceItems;
    private Dispatch phoneEntry;
    private Dispatch storageEntry;

    @BeforeEach
    void setUp() throws Exception {
        windows = mock(WindowsAutomation.class);
        resolver = new PhoneFolderResolver();
        computer = mock(Dispatch.class);
        device = mock(Dispatch.class);
        storage = mock(Dispatch.class);
        computerItems = mock(Dispatch.class);
        deviceItems = mock(Dispatch.class);
        phoneEntry = mock(Dispatch.class);
        storageEntry = mock(Dispatch.class);
        when(windows.computer()).thenReturn(computer);
        when(computer.callObject("Items")).thenReturn(computerItems);
        when(computerItems.intProperty("Count")).thenReturn(1);
        when(computerItems.callObject("Item", 0)).thenReturn(phoneEntry);
        when(phoneEntry.stringProperty("Name")).thenReturn("PHONE");
        when(phoneEntry.booleanProperty("IsFolder")).thenReturn(true);
        when(phoneEntry.objectProperty("GetFolder")).thenReturn(device);
        when(device.callObject("Items")).thenReturn(deviceItems);
        when(deviceItems.intProperty("Count")).thenReturn(1);
        when(deviceItems.callObject("Item", 0)).thenReturn(storageEntry);
        when(storageEntry.stringProperty("Name")).thenReturn("Storage");
        when(storageEntry.booleanProperty("IsFolder")).thenReturn(true);
        when(storageEntry.objectProperty("GetFolder")).thenReturn(storage);
    }

    @Test
    void resolvesDeviceAndStorageCaseInsensitivelyAndTransfersOwnership() throws Exception {
        assertSame(storage, resolver.resolve(windows, PhoneLocation.parse("This PC\\Phone\\Storage")));
        verify(computer).close();
        verify(device).close();
        verify(storage, never()).close();
        verify(computerItems).close();
        verify(deviceItems).close();
    }

    @Test
    void rejectsFilesystemDeviceAndClosesParent() throws Exception {
        when(phoneEntry.booleanProperty("IsFileSystem")).thenReturn(true);
        assertTrue(assertThrows(IOException.class, () -> resolver.resolve(windows, PhoneLocation.parse("This PC\\Phone\\Storage"))).getMessage().contains("absolute drive path"));
        verify(computer).close();
    }

    @Test
    void rejectsUnavailableComputer() throws Exception {
        when(windows.computer()).thenReturn(null);
        assertEquals("Windows This PC is unavailable.", assertThrows(IOException.class, () -> resolver.resolve(windows, PhoneLocation.parse("This PC\\Phone\\Storage"))).getMessage());
    }

    @Test
    void retriesMissingDeviceAndEventuallyFails() throws Exception {
        when(computerItems.intProperty("Count")).thenReturn(0);
        assertThrows(IOException.class, () -> resolver.resolve(windows, PhoneLocation.parse("This PC\\Phone\\Storage")));
        verify(computer, times(4)).callObject("Items");
        verify(computerItems, times(4)).close();
        verify(computer).close();
    }

    @Test
    void interruptionStopsResolutionAndReleasesParent() throws Exception {
        try {
            Thread.currentThread().interrupt();
            assertThrows(IOException.class, () -> resolver.resolve(windows, PhoneLocation.parse("This PC\\Phone\\Storage")));
            verify(computer).close();
        } finally {
            Thread.interrupted();
        }
    }
}