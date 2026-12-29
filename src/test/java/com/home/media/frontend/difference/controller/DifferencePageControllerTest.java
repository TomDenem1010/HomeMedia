package com.home.media.frontend.difference.controller;

import com.home.media.difference.controller.DifferenceController;
import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.ComparisonTimeoutException;
import com.home.media.frontend.difference.model.ComparisonPage;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.servlet.ModelAndView;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DifferencePageControllerTest {
    private DifferenceController difference;
    private DifferencePageController controller;
    private BindingResult binding;
    private ComparisonRequest request;

    @BeforeEach
    void setUp() {
        difference = mock(DifferenceController.class);
        controller = new DifferencePageController(difference);
        binding = mock(BindingResult.class);
        request = new ComparisonRequest("first", "second");
    }

    @Test
    void rendersEmptyComparisonForm() {
        var page = page(controller.comparison());
        assertEquals("", page.request().firstPath());
        assertNull(page.result());
        assertTrue(page.errors().isEmpty());
    }

    @Test
    void rendersComparisonResult() {
        var result = new ComparisonResponse("first", "second", 0, 0, 0, List.of(), List.of(), List.of());
        when(difference.compare(request)).thenReturn(result);
        assertSame(result, page(controller.compare(request, binding)).result());
    }

    @Test
    void displaysValidationFailureWithoutScanning() {
        when(binding.getFieldErrors()).thenReturn(List.of(new FieldError("request", "firstPath", "Required")));
        var page = page(controller.compare(request, binding));
        assertEquals("Required", page.errors().getFirst().message());
        assertSame(request, page.request());
        verifyNoInteractions(difference);
    }

    @Test
    void displaysScanFailure() {
        when(difference.compare(request)).thenThrow(new ComparisonException("secondPath", "Unavailable"));
        var page = page(controller.compare(request, binding));
        assertEquals("secondPath", page.errors().getFirst().field());
        assertEquals("Unavailable", page.errors().getFirst().message());
        assertNull(page.result());
    }

    @Test
    void displaysTimeoutAsComparisonErrorInsteadOfLocationAccessFailure() {
        var timeout = new ComparisonTimeoutException(Duration.ofSeconds(30));
        when(difference.compare(request)).thenThrow(timeout);
        var page = page(controller.compare(request, binding));
        assertNull(page.result());
        assertNull(page.errors().getFirst().field());
        assertEquals(timeout.getMessage(), page.errors().getFirst().message());
        assertSame(request, page.request());
    }
    private ComparisonPage page(ModelAndView view) {
        assertEquals("difference/comparison", view.getViewName());
        return (ComparisonPage)view.getModel().get("page");
    }
}