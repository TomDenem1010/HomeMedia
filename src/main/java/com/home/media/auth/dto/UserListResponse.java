package com.home.media.auth.dto;

import java.util.List;

public record UserListResponse(List<UserResponse> users) {

    public UserListResponse {
        users = List.copyOf(users);
    }
}
