package com.home.media.video.service;

import java.util.Locale;
import java.util.Map;
import org.springframework.http.MediaType;

public final class VideoFileFormat {

    private static final Map<String, MediaType> TYPES = Map.of(
            "mp4", MediaType.parseMediaType("video/mp4"));

    private VideoFileFormat() {
    }

    public static boolean supports(String fileName) {
        return TYPES.containsKey(extension(fileName));
    }

    public static MediaType contentType(String fileName) {
        return TYPES.getOrDefault(extension(fileName), MediaType.APPLICATION_OCTET_STREAM);
    }

    private static String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }
}
