package com.home.media.auth.exception;

import com.home.media.common.exception.MediaException;
import lombok.Getter;

@Getter
public class UserManagementException extends MediaException {

    private final String field;

    public UserManagementException(String field, String message) {
        super(message);
        this.field = field;
    }
}
