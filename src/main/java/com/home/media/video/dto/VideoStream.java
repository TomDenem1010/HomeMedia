package com.home.media.video.dto;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

public record VideoStream(Resource file, MediaType contentType) {
}
