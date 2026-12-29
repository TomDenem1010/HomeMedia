package com.home.media.common.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class InternalMediaExceptionTest {
    private InternalMediaException exception;

    @BeforeEach
    void setUp() {
        exception = new InternalMediaException();
    }

    @Test
    void providesGenericMessageWithoutLeakingImplementationDetails() {
        assertEquals("An internal media error occurred.", exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    void retainsUnexpectedFailureAsCause() {
        var cause = new IllegalStateException("Private database details");
        var wrapped = new InternalMediaException(cause);
        assertEquals(exception.getMessage(), wrapped.getMessage());
        assertSame(cause, wrapped.getCause());
    }
}