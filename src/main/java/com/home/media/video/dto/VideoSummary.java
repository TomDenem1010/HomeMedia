package com.home.media.video.dto;

import java.util.List;

public record VideoSummary(Long id, String name, String parentFolderName, List<String> actors) {

    public VideoSummary {
        actors = List.copyOf(actors);
    }
}
