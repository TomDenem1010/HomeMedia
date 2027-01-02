package com.home.media.video.dto;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VideoSearchResponseTest {

    @Test
    void copiesVideoAndSuggestionLists() {
        var video = new VideoSummary(1L, "Walk", "Clips", List.of("Ada"));
        var videos = new ArrayList<>(List.of(video));
        var actors = new ArrayList<>(List.of("Ada"));
        var folders = new ArrayList<>(List.of("Clips"));
        var response = new VideoSearchResponse(videos, actors, folders);

        videos.clear();
        actors.clear();
        folders.clear();

        assertEquals(List.of(video), response.videos());
        assertEquals(List.of("Ada"), response.actors());
        assertEquals(List.of("Clips"), response.parentFolders());
        assertThrows(UnsupportedOperationException.class, () -> response.videos().clear());
        assertThrows(UnsupportedOperationException.class, () -> response.actors().clear());
        assertThrows(UnsupportedOperationException.class, () -> response.parentFolders().clear());
    }
}
