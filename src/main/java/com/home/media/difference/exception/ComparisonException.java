package com.home.media.difference.exception;

import lombok.Getter;

@Getter
public class ComparisonException extends RuntimeException {

    private final String field;

    public ComparisonException(String field, String message) {
        super(message);
        this.field = field;
    }
}
