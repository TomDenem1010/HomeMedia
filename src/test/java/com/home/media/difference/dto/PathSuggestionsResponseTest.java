package com.home.media.difference.dto;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PathSuggestionsResponseTest {
    private ArrayList<String> source;
    private PathSuggestionsResponse response;

    @BeforeEach
    void setUp() {
        source = new ArrayList<>(List.of("C:\\Media"));
        response = new PathSuggestionsResponse(source);
    }

    @Test
    void copiesPathsAndPreventsCallerMutation() {
        source.clear();
        assertEquals(List.of("C:\\Media"), response.paths());
        assertThrows(UnsupportedOperationException.class, () -> response.paths().clear());
    }
}