package com.home.media.video.controller;

import com.home.media.video.dto.VideoStream;
import com.home.media.video.repository.VideoRepository;
import com.home.media.video.service.VideoFileFormat;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VideoStreamController {

    private final VideoRepository videos;

    public VideoStream open(Long id) {
        var video = videos.findByIdAndActiveTrue(id).orElse(null);
        if (video == null || !VideoFileFormat.supports(video.getFileName())) {
            return new VideoStream(null, null);
        }

        Path file = Path.of(video.getParentFolder().getFullPath()).resolve(video.getFileName());
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || !Files.isReadable(file)) {
            return new VideoStream(null, null);
        }

        return new VideoStream(new FileSystemResource(file), VideoFileFormat.contentType(video.getFileName()));
    }
}
