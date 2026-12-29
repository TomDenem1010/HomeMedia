package com.home.media.difference.exception;

import com.home.media.common.exception.MediaException;
import lombok.Getter;

@Getter
public class ComparisonException extends MediaException {

    private final String field;

    public ComparisonException(String field, String message) {
        super(message);
        this.field = field;
    }

    public ComparisonException(String field, String message, Throwable cause) {
        super(message, cause);
        this.field = field;
    }
}
