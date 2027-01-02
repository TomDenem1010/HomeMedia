package com.home.media.video.service;

import com.home.media.video.dto.VideoFilter;
import com.home.media.video.dto.VideoSearchResponse;
import com.home.media.video.dto.VideoSummary;
import com.home.media.video.entity.Video;
import com.home.media.video.entity.VideoActor;
import com.home.media.video.entity.VideoParentFolder;
import com.home.media.video.repository.VideoActorRepository;
import com.home.media.video.repository.VideoParentFolderRepository;
import com.home.media.video.repository.VideoRepository;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoCatalogServiceTest {
    private VideoRepository videos;
    private VideoActorRepository actors;
    private VideoParentFolderRepository folders;
    private VideoCatalogService service;

    @BeforeEach
    void setUp() {
        videos = mock(VideoRepository.class);
        actors = mock(VideoActorRepository.class);
        folders = mock(VideoParentFolderRepository.class);
        service = new VideoCatalogService(videos, actors, folders);
    }

    @Test
    void trimsAndEscapesFiltersAndMapsSearchResults() {
        var folder = new VideoParentFolder("Clips", "C:\\Videos\\Clips");
        var video = spy(new Video("Walk_100%!", "Walk_100%!.mp4", folder,
                Set.of(new VideoActor("Bea"), new VideoActor("Ada"))));
        when(video.getId()).thenReturn(42L);
        when(videos.search("%walk!_100!%!!%", "%bea%", "%clips%")).thenReturn(List.of(video));
        when(actors.findNames()).thenReturn(List.of("Ada", "Bea", "Chris"));
        when(folders.findNames()).thenReturn(List.of("Clips", "Other"));

        var result = service.search(new VideoFilter(" Walk_100%! ", " BEA", "Clips "));
        assertEquals(new VideoSearchResponse(
                List.of(new VideoSummary(42L, "Walk_100%!", "Clips", List.of("Ada", "Bea"))),
                List.of("Ada", "Bea", "Chris"), List.of("Clips", "Other")), result);
    }

    @Test
    void treatsNullAndBlankFiltersAsAbsent() {
        assertEquals(new VideoSearchResponse(List.of(), List.of(), List.of()),
                service.search(new VideoFilter(null, " ", "")));
        verify(videos).search(null, null, null);
    }
}
