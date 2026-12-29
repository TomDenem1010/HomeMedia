package com.home.media.difference.controller;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.dto.PathSuggestionsResponse;
import com.home.media.difference.service.DifferenceService;
import com.home.media.difference.service.PathSuggestionService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DifferenceControllerTest {
    private DifferenceService service;
    private DifferenceController controller;
    private PathSuggestionService suggestions;

    @BeforeEach
    void setUp() {
        service = mock(DifferenceService.class);
        suggestions = mock(PathSuggestionService.class);
        controller = new DifferenceController(service, suggestions);
    }

    @Test
    void delegatesComparisonAndReturnsSameRecord() {
        var request = new ComparisonRequest("first", "second");
        var response = new ComparisonResponse("first", "second", 0, 0, 0, List.of(), List.of(), List.of());
        when(service.compare(request)).thenReturn(response);
        assertSame(response, controller.compare(request));
        verify(service).compare(request);
    }

    @Test
    void returnsSavedSuggestionsAsRecord() {
        var response = new PathSuggestionsResponse(List.of("C:\\Media"));
        when(suggestions.listPaths()).thenReturn(response);
        assertSame(response, controller.pathSuggestions());
        verify(suggestions).listPaths();
    }
}