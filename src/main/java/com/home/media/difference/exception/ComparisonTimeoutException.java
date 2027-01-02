package com.home.media.difference.exception;

import java.time.Duration;

import com.home.media.common.exception.MediaException;

public final class ComparisonTimeoutException extends MediaException {

    public ComparisonTimeoutException(Duration timeout) {
        super("The comparison timed out after " 
                + timeout.toSeconds()
                + " seconds.");
    }
}
