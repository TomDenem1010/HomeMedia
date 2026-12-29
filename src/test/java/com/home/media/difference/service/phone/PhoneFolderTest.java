package com.home.media.difference.service.phone;

import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class PhoneFolderTest {
    private Dispatch handle;
    private PhoneFolder folder;

    @BeforeEach
    void setUp() {
        handle = mock(Dispatch.class);
        folder = new PhoneFolder(handle, "Movies", "This PC\\Phone\\Movies");
    }

    @Test
    void buildsExplorerChildPathWithoutFilesystemAccess() {
        assertEquals("This PC\\Phone\\Movies\\file.mkv", folder.childPath("file.mkv"));
        assertSame(handle, folder.handle());
        assertEquals("Movies", folder.name());
    }
}