package com.home.media.common.exception;

import com.home.media.auth.exception.UserManagementException;
import com.home.media.auth.exception.UserNotFoundException;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.ComparisonTimeoutException;
import com.home.media.difference.exception.LocationScanException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MediaExceptionTest {
    private Throwable cause;
    private MediaException exception;

    @BeforeEach
    void setUp() {
        cause = new IllegalStateException("Underlying failure");
        exception = new ExampleMediaException("Known application error", cause);
    }

    @Test
    void preservesMessageAndCause() {
        assertEquals("Known application error", exception.getMessage());
        assertSame(cause, exception.getCause());
        assertEquals("Message only", new ExampleMediaException("Message only").getMessage());
    }

    @Test
    void applicationExceptionsShareTheMediaHierarchy() {
        for (Class<?> type : List.of(InternalMediaException.class, InvalidMediaArgumentException.class,
                UserManagementException.class, UserNotFoundException.class, ComparisonException.class,
                ComparisonTimeoutException.class, LocationScanException.class)) {
            assertTrue(MediaException.class.isAssignableFrom(type), type.getName());
        }
    }

    private static final class ExampleMediaException extends MediaException {
        private ExampleMediaException(String message) {
            super(message);
        }

        private ExampleMediaException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}