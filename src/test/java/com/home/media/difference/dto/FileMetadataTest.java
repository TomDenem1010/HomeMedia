package com.home.media.difference.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileMetadataTest {
    private FileMetadata file;

    @BeforeEach
    void setUp() {
        file = new FileMetadata("movie.mkv", 3000000001L, "Movies", "root/Movies/movie.mkv");
    }

    @Test
    void preservesExactByteSizeAndPaths() {
        assertEquals(3000000001L, file.size());
        assertEquals("movie.mkv", file.name());
        assertEquals("Movies", file.folder());
        assertEquals("root/Movies/movie.mkv", file.fullPath());
    }
}