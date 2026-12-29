package com.home.media.common.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class InvalidMediaArgumentExceptionTest {
    private InvalidMediaArgumentException exception;

    @BeforeEach
    void setUp() {
        exception = new InvalidMediaArgumentException("The path must not be blank.");
    }

    @Test
    void identifiesAnIntentionalArgumentFailure() {
        assertInstanceOf(MediaException.class, exception);
        assertEquals("The path must not be blank.", exception.getMessage());
    }
}