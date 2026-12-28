package com.home.media.frontend.auth.model;

import com.home.media.auth.dto.UserResponse;

import java.util.List;

public record UserListPage(List<UserResponse> users) {

    public UserListPage {
        users = List.copyOf(users);
    }
}
