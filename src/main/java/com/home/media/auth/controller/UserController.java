package com.home.media.auth.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import com.home.media.auth.dto.AuthorityListResponse;
import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.dto.UpdateUserRequest;
import com.home.media.auth.dto.UserListResponse;
import com.home.media.auth.dto.UserLookup;
import com.home.media.auth.dto.UserResponse;
import com.home.media.auth.dto.UserAccessRequest;
import com.home.media.auth.dto.UserAccessResponse;
import com.home.media.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class UserController {

    private final UserService userService;

    public UserAccessResponse getAccess(UserAccessRequest request) {
        return userService.getAccess(request);
    }

    public UserListResponse listUsers() {
        return new UserListResponse(userService.listUsers());
    }

    public AuthorityListResponse listAuthorities() {
        return new AuthorityListResponse(userService.listAuthorities());
    }

    public UserResponse getUser(UserLookup request) {
        return userService.getUser(request);
    }

    public UserResponse createUser(CreateUserRequest request) {
        return userService.createUser(request);
    }

    public UserResponse updateUser(UpdateUserRequest request) {
        return userService.updateUser(request);
    }
}
