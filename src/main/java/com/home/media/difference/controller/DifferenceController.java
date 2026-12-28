package com.home.media.difference.controller;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.service.DifferenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Record-based entry point for callers outside the difference module. */
@Component
@RequiredArgsConstructor
public class DifferenceController {

    private final DifferenceService differenceService;

    public ComparisonResponse compare(ComparisonRequest request) {
        return differenceService.compare(request);
    }
}
