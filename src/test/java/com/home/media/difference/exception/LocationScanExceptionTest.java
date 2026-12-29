package com.home.media.difference.exception;

import com.home.media.common.exception.MediaException;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class LocationScanExceptionTest {
    private Throwable cause;
    private LocationScanException exception;

    @BeforeEach
    void setUp() {
        cause = new IOException("Device disconnected");
        exception = new LocationScanException("The location could not be scanned.", cause);
    }

    @Test
    void retainsCauseAsKnownApplicationFailure() {
        assertInstanceOf(MediaException.class, exception);
        assertEquals("The location could not be scanned.", exception.getMessage());
        assertSame(cause, exception.getCause());
        assertNull(new LocationScanException("Unavailable").getCause());
    }
}