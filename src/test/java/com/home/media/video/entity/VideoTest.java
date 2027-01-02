package com.home.media.video.entity;

import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VideoTest {

    @Test
    void createsActiveEntitiesAndCopiesActorAssociations() {
        var folder = new VideoParentFolder("Clips", "C:\\Videos\\Clips");
        var actor = new VideoActor("Ada");
        var actors = new LinkedHashSet<>(Set.of(actor));
        var video = new Video("Walk", "Walk.mp4", folder, actors);

        actors.clear();

        assertTrue(video.isActive());
        assertTrue(folder.isActive());
        assertTrue(actor.isActive());
        assertEquals(Set.of(actor), video.getActors());
    }
}
