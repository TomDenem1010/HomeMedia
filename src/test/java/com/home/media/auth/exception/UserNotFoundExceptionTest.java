package com.home.media.auth.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserNotFoundExceptionTest {
    private UserNotFoundException exception;

    @BeforeEach
    void setUp() throws Exception {
        exception = new UserNotFoundException();
    }

    @Test
    void describesMissingUser() {
        assertEquals("The requested user does not exist.", exception.getMessage());
    }
}