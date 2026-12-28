package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Pattern;

import java.util.Set;

public record UpdateUserRequest(
        @NotNull @Positive Long id,
        @NotNull @PositiveOrZero Long version,
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}",
                message = "Use 3–50 letters, numbers, dots, underscores or hyphens.") String username,
        @Pattern(regexp = "(?s)(?:|.{12,128})",
                message = "Leave blank to keep the password, or use 12–128 characters.") String password,
        Set<Authority> authorities) {

    public UpdateUserRequest {
        authorities = authorities == null ? Set.of() : Set.copyOf(authorities);
    }

    @Override
    public String toString() {
        return "UpdateUserRequest[id=" + id + ", version=" + version + ", username=" + username
                + ", password=[REDACTED], authorities=" + authorities + "]";
    }
}
