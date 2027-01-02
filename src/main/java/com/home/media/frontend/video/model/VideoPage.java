package com.home.media.frontend.video.model;

import com.home.media.video.dto.VideoFilter;
import com.home.media.video.dto.VideoImportResponse;
import com.home.media.video.dto.VideoSearchResponse;
import com.home.media.video.dto.VideoSummary;

public record VideoPage(VideoFilter filter, VideoSearchResponse results, VideoSummary selected,
                        String importPath, VideoImportResponse imported, String error) {
}
