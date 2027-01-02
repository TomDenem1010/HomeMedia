package com.home.media.video.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class VideoParentFolderTest {

    @Test
    void derivesFolderKeyFromFullPathRegardlessOfDisplayName() {
        var first = new VideoParentFolder("Clips", "C:\\Videos\\Clips");
        var samePath = new VideoParentFolder("Other name", first.getFullPath());
        var sameName = new VideoParentFolder("Clips", "D:\\Videos\\Clips");

        assertEquals(64, first.getFullPathKey().length());
        assertEquals(first.getFullPathKey(), samePath.getFullPathKey());
        assertNotEquals(first.getFullPathKey(), sameName.getFullPathKey());
    }
}
