package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;

import java.util.List;

public record AuthorityListResponse(List<Authority> authorities) {

    public AuthorityListResponse {
        authorities = List.copyOf(authorities);
    }
}
