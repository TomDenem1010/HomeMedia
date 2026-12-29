package com.home.media.common.exception;

public class InternalMediaException extends MediaException {

    public InternalMediaException() {
        super("An internal media error occurred.");
    }

    public InternalMediaException(Throwable cause) {
        super("An internal media error occurred.", cause);
    }
}
