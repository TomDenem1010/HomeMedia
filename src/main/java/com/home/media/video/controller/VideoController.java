package com.home.media.video.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;
import com.home.media.video.dto.VideoFilter;
import com.home.media.video.dto.VideoImportRequest;
import com.home.media.video.dto.VideoImportResponse;
import com.home.media.video.dto.VideoSearchResponse;
import com.home.media.video.service.VideoCatalogService;
import com.home.media.video.service.VideoImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class VideoController {

    private final VideoCatalogService catalog;
    private final VideoImportService importer;

    public VideoImportResponse importVideos(VideoImportRequest request) {
        return importer.importVideos(request);
    }

    public VideoSearchResponse search(VideoFilter filter) {
        return catalog.search(filter);
    }
}
