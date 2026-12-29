package com.home.media.auth.config;

import jakarta.validation.Validation;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BootstrapPropertiesTest {
    private BootstrapProperties properties;

    @BeforeEach
    void setUp() {
        properties = new BootstrapProperties("admin", "sensitive-password");
    }

    @Test
    void redactsPasswordWhileRetainingConfiguration() {
        assertEquals("admin", properties.username());
        assertEquals("sensitive-password", properties.password());
        assertFalse(properties.toString().contains("sensitive-password"));
        assertTrue(properties.toString().contains("[REDACTED]"));
    }

    @Test
    void validatesRequiredBootstrapCredentials() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(new BootstrapProperties("admin", "valid-password-123")).isEmpty());
            var fields = validator.validate(new BootstrapProperties("bad user", "short")).stream().map((v) -> v.getPropertyPath().toString()).collect(Collectors.toSet());
            assertEquals(Set.of("username", "password"), fields);
        }
    }
}