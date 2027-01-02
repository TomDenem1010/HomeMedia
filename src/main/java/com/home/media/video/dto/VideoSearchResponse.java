package com.home.media.video.dto;

import java.util.List;

public record VideoSearchResponse(List<VideoSummary> videos, List<String> actors, List<String> parentFolders) {

    public VideoSearchResponse {
        videos = List.copyOf(videos);
        actors = List.copyOf(actors);
        parentFolders = List.copyOf(parentFolders);
    }
}
