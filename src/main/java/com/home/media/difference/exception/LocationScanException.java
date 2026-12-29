package com.home.media.difference.exception;

import com.home.media.common.exception.MediaException;

public class LocationScanException extends MediaException {

    public LocationScanException(String message) {
        super(message);
    }

    public LocationScanException(String message, Throwable cause) {
        super(message, cause);
    }
}
