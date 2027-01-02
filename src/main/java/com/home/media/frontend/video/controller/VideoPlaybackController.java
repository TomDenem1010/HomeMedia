package com.home.media.frontend.video.controller;

import com.home.media.video.controller.VideoStreamController;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class VideoPlaybackController {

    private final VideoStreamController videoStreamController;

    @GetMapping("/video/{id}/stream")
    public ResponseEntity<Resource> stream(@PathVariable Long id) {
        var stream = videoStreamController.open(id);
        if (stream.file() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(stream.contentType())
                .body(stream.file());
    }
}
