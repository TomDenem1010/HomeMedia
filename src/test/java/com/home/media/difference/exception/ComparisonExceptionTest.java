package com.home.media.difference.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ComparisonExceptionTest {
    private ComparisonException exception;

    @BeforeEach
    void setUp() {
        exception = new ComparisonException("field", "Failure");
    }

    @Test
    void carriesFieldAndMessage() {
        assertEquals("field", exception.getField());
        assertEquals("Failure", exception.getMessage());
        assertNull(new ComparisonException(null, "Conflict").getField());
    }
}