package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;

import java.util.Set;

public record UserResponse(Long id, String username, Set<Authority> authorities, long version) {

    public UserResponse {
        authorities = Set.copyOf(authorities);
    }
}
