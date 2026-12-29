package com.home.media.auth.exception;

import com.home.media.common.exception.MediaException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class UserNotFoundException extends MediaException {

    public UserNotFoundException() {
        super("The requested user does not exist.");
    }
}
