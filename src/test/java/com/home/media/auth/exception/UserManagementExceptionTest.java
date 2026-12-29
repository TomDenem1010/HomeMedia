package com.home.media.auth.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserManagementExceptionTest {
    private UserManagementException exception;

    @BeforeEach
    void setUp() {
        exception = new UserManagementException("field", "Failure");
    }

    @Test
    void carriesFieldAndMessage() {
        assertEquals("field", exception.getField());
        assertEquals("Failure", exception.getMessage());
        assertNull(new UserManagementException(null, "Conflict").getField());
    }
}