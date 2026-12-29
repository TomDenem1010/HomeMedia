package com.home.media.difference.controller;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.service.DifferenceService;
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

    @BeforeEach
    void setUp() {
        service = mock(DifferenceService.class);
        controller = new DifferenceController(service);
    }

    @Test
    void delegatesComparisonAndReturnsSameRecord() {
        var request = new ComparisonRequest("first", "second");
        var response = new ComparisonResponse("first", "second", 0, 0, 0, List.of(), List.of(), List.of());
        when(service.compare(request)).thenReturn(response);
        assertSame(response, controller.compare(request));
        verify(service).compare(request);
    }
}