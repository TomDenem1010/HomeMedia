package com.home.media.video.dto;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VideoSummaryTest {

    @Test
    void copiesActorNames() {
        var actors = new ArrayList<>(List.of("Ada"));
        var summary = new VideoSummary(1L, "Walk", "Clips", actors);

        actors.clear();

        assertEquals(List.of("Ada"), summary.actors());
        assertThrows(UnsupportedOperationException.class, () -> summary.actors().clear());
    }
}
