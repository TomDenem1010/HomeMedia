package com.home.media.difference.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.dto.PathSuggestionsResponse;
import com.home.media.difference.service.DifferenceService;
import com.home.media.difference.service.PathSuggestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class DifferenceController {

    private final DifferenceService differenceService;
    private final PathSuggestionService pathSuggestionService;

    public PathSuggestionsResponse pathSuggestions() {
        return pathSuggestionService.listPaths();
    }

    public ComparisonResponse compare(ComparisonRequest request) {
        return differenceService.compare(request);
    }
}
