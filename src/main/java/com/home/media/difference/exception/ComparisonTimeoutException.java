package com.home.media.difference.exception;

import java.time.Duration;

public final class ComparisonTimeoutException extends ComparisonException {

    public ComparisonTimeoutException(Duration timeout) {
        super(null, "The comparison timed out after " + timeout.toSeconds()
                + " seconds. Try comparing smaller folders.");
    }
}
