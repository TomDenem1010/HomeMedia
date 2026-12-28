package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;

import java.util.Set;

public record UserAccessResponse(Set<Authority> authorities) {

    public UserAccessResponse {
        authorities = Set.copyOf(authorities);
    }
}
