package com.home.media.auth.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration for creating the first user when no users exist.
 *
 * @param username username of the initial AUTH user
 * @param password initial user's password, hashed before persistence
 */
@Validated
@ConfigurationProperties("app.bootstrap")
public record BootstrapProperties(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}") String username,
        @NotBlank @Size(min = 12, max = 128) String password) {

    @Override
    public String toString() {
        return "BootstrapProperties[username=" + username + ", password=[REDACTED]]";
    }
}
