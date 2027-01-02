package com.home.media.video.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VideoFileFormatTest {

    @Test
    void recognizesMp4ExtensionsRegardlessOfCase() {
        assertTrue(VideoFileFormat.supports("video.mp4"));
        assertTrue(VideoFileFormat.supports("video.final.MP4"));
        assertEquals(MediaType.parseMediaType("video/mp4"), VideoFileFormat.contentType("video.MP4"));
    }

    @Test
    void rejectsOtherFormatsAndMissingExtensions() {
        assertFalse(VideoFileFormat.supports("video.webm"));
        assertFalse(VideoFileFormat.supports("video.mp4.bak"));
        assertFalse(VideoFileFormat.supports("video"));
        assertFalse(VideoFileFormat.supports(".mp4"));
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, VideoFileFormat.contentType("video.webm"));
    }
}
