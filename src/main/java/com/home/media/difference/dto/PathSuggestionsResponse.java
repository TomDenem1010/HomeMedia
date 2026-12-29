package com.home.media.difference.dto;

import java.util.List;

public record PathSuggestionsResponse(List<String> paths) {

    public PathSuggestionsResponse {
        paths = List.copyOf(paths);
    }
}
