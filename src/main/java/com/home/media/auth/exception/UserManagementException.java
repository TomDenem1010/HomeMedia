package com.home.media.auth.exception;

import lombok.Getter;

@Getter
public class UserManagementException extends RuntimeException {

    private final String field;

    public UserManagementException(String field, String message) {
        super(message);
        this.field = field;
    }
}
