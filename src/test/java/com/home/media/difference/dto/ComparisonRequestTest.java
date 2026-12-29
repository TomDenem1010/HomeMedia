package com.home.media.difference.dto;

import jakarta.validation.Validation;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComparisonRequestTest {
    private ComparisonRequest request;

    @BeforeEach
    void setUp() {
        request = new ComparisonRequest("  first  ", "second");
    }

    @Test
    void preservesRawPathsForServiceNormalization() {
        assertEquals("  first  ", request.firstPath());
        assertEquals("second", request.secondPath());
    }

    @Test
    void requiresBothPathsAndRejectsOversizedPaths() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(new ComparisonRequest("first", "second")).isEmpty());
            var fields = validator.validate(new ComparisonRequest(" ", " ")).stream().map((v) -> v.getPropertyPath().toString()).collect(Collectors.toSet());
            assertEquals(Set.of("firstPath", "secondPath"), fields);
            assertFalse(validator.validate(new ComparisonRequest("a".repeat(32768), "second")).isEmpty());
        }
    }
}