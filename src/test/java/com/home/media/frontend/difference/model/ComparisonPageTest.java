package com.home.media.frontend.difference.model;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.frontend.common.model.FormError;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ComparisonPageTest {
    private ComparisonRequest request;
    private ArrayList<FormError> source;
    private ComparisonPage page;
    private ArrayList<String> suggestions;

    @BeforeEach
    void setUp() {
        request = new ComparisonRequest("first", "second");
        source = new ArrayList<>(List.of(new FormError("firstPath", "Unavailable")));
        suggestions = new ArrayList<>(List.of("C:\\Media"));
        page = new ComparisonPage(request, null, source, suggestions);
    }

    @Test
    void retainsRequestAndCopiesErrors() {
        source.clear();
        assertSame(request, page.request());
        assertNull(page.result());
        assertEquals(1, page.errors().size());
        assertThrows(UnsupportedOperationException.class, () -> page.errors().clear());
    }

    @Test
    void copiesSavedSuggestions() {
        suggestions.clear();
        assertEquals(List.of("C:\\Media"), page.pathSuggestions());
        assertThrows(UnsupportedOperationException.class, () -> page.pathSuggestions().clear());
    }
}