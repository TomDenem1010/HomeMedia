package com.home.media.video.controller;

import com.home.media.video.dto.VideoStream;
import com.home.media.video.entity.Video;
import com.home.media.video.entity.VideoParentFolder;
import com.home.media.video.repository.VideoRepository;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoStreamControllerTest {
    private VideoRepository videos;
    private VideoStreamController controller;
    private Path folder;

    @BeforeEach
    void setUp() {
        videos = mock(VideoRepository.class);
        controller = new VideoStreamController(videos);
        folder = Path.of("clips").toAbsolutePath();
    }

    @Test
    void returnsFileResourceForActiveReadableMp4() {
        registerVideo("Walk.MP4");
        Path file = folder.resolve("Walk.MP4");
        try (var files = mockStatic(Files.class)) {
            files.when(() -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)).thenReturn(true);
            files.when(() -> Files.isReadable(file)).thenReturn(true);

            var stream = controller.open(1L);
            var resource = assertInstanceOf(FileSystemResource.class, stream.file());
            assertEquals(file, Path.of(resource.getPath()));
            assertEquals(MediaType.parseMediaType("video/mp4"), stream.contentType());
        }
    }

    @Test
    void returnsEmptyStreamWhenNoActiveVideoExists() {
        assertEquals(new VideoStream(null, null), controller.open(1L));
        verify(videos).findByIdAndActiveTrue(1L);
    }

    @Test
    void rejectsUnsupportedFormatBeforeAccessingFile() {
        registerVideo("Walk.webm");
        try (var files = mockStatic(Files.class)) {
            assertEquals(new VideoStream(null, null), controller.open(1L));
            files.verifyNoInteractions();
        }
    }

    @Test
    void returnsEmptyStreamWhenFileIsMissingOrUnreadable() {
        registerVideo("Walk.mp4");
        Path file = folder.resolve("Walk.mp4");
        try (var files = mockStatic(Files.class)) {
            assertEquals(new VideoStream(null, null), controller.open(1L));

            files.when(() -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)).thenReturn(true);
            files.when(() -> Files.isReadable(file)).thenReturn(false);
            assertEquals(new VideoStream(null, null), controller.open(1L));
        }
    }

    private void registerVideo(String fileName) {
        var parent = new VideoParentFolder("clips", folder.toString());
        when(videos.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(new Video("Walk", fileName, parent, Set.of())));
    }
}
