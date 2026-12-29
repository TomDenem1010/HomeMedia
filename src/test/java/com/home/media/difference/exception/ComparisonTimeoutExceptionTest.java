package com.home.media.difference.exception;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ComparisonTimeoutExceptionTest {
    private ComparisonTimeoutException exception;

    @BeforeEach
    void setUp() {
        exception = new ComparisonTimeoutException(Duration.ofSeconds(30));
    }

    @Test
    void identifiesWholeComparisonTimeoutWithActionableMessage() {
        assertNull(exception.getField());
        assertEquals("The comparison timed out after 30 seconds. Try comparing smaller folders.", exception.getMessage());
    }
}