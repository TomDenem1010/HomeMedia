package com.home.media.frontend.common.model;

import com.home.media.auth.model.Authority;

import java.util.Set;

public record Navigation(Set<Authority> authorities, String activeSection) {

    public Navigation {
        authorities = Set.copyOf(authorities);
    }

    public boolean authAllowed() {
        return authorities.contains(Authority.AUTH);
    }

    public boolean differenceAllowed() {
        return authorities.contains(Authority.DIFFERENCE);
    }
}
