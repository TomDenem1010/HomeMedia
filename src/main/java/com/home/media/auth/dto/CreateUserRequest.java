package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}",
                message = "Use 3–50 letters, numbers, dots, underscores or hyphens.") String username,
        @NotBlank @Size(min = 12, max = 128,
                message = "Use a password of 12–128 characters.") String password,
        Set<Authority> authorities) {

    public CreateUserRequest {
        authorities = authorities == null ? Set.of() : Set.copyOf(authorities);
    }

    @Override
    public String toString() {
        return "CreateUserRequest[username=" + username + ", password=[REDACTED], authorities=" + authorities + "]";
    }
}
