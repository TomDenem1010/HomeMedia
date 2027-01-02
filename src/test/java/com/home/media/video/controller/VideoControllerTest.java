package com.home.media.video.controller;

import com.home.media.video.dto.VideoFilter;
import com.home.media.video.dto.VideoImportRequest;
import com.home.media.video.dto.VideoImportResponse;
import com.home.media.video.dto.VideoSearchResponse;
import com.home.media.video.service.VideoCatalogService;
import com.home.media.video.service.VideoImportService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoControllerTest {
    private VideoCatalogService catalog;
    private VideoImportService importer;
    private VideoController controller;

    @BeforeEach
    void setUp() {
        catalog = mock(VideoCatalogService.class);
        importer = mock(VideoImportService.class);
        controller = new VideoController(catalog, importer);
    }

    @Test
    void delegatesImportAndReturnsSameRecord() {
        var request = new VideoImportRequest("C:\\Videos");
        var response = new VideoImportResponse(1, 2);
        when(importer.importVideos(request)).thenReturn(response);

        assertSame(response, controller.importVideos(request));
        verify(importer).importVideos(request);
    }

    @Test
    void delegatesSearchAndReturnsSameRecord() {
        var filter = new VideoFilter("walk", null, "clips");
        var response = new VideoSearchResponse(List.of(), List.of("Ada"), List.of("clips"));
        when(catalog.search(filter)).thenReturn(response);

        assertSame(response, controller.search(filter));
        verify(catalog).search(filter);
    }
}
