package com.home.media.frontend.auth.model;

import com.home.media.auth.model.Authority;
import com.home.media.frontend.common.model.FormError;

import java.util.List;
import java.util.Set;

public record UserFormPage(Long id, Long version, String username, Set<Authority> authorities,
                           List<Authority> availableAuthorities, List<FormError> errors) {

    public UserFormPage {
        authorities = Set.copyOf(authorities);
        availableAuthorities = List.copyOf(availableAuthorities);
        errors = List.copyOf(errors);
    }

    public boolean editing() {
        return id != null;
    }
}
