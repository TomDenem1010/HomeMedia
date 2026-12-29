package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;
import jakarta.validation.Validation;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateUserRequestTest {
    private HashSet<Authority> source;
    private UpdateUserRequest request;

    @BeforeEach
    void setUp() {
        source = new HashSet<>(Set.of(Authority.DIFFERENCE));
        request = new UpdateUserRequest(1L, 2L, "admin", "sensitive-password", source);
    }

    @Test
    void copiesAuthoritiesAndRedactsPassword() {
        source.clear();
        assertEquals(Set.of(Authority.DIFFERENCE), request.authorities());
        assertEquals(2L, request.version());
        assertFalse(request.toString().contains("sensitive-password"));
        assertThrows(UnsupportedOperationException.class, () -> request.authorities().clear());
    }

    @Test
    void acceptsKeepingPasswordAndClearingPermissions() {
        var request = new UpdateUserRequest(1L, 0L, "admin", null, null);
        assertNull(request.password());
        assertTrue(request.authorities().isEmpty());
    }

    @Test
    void validatesIdentifiersAndOptionalReplacementPassword() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(new UpdateUserRequest(1L, 0L, "admin", "", null)).isEmpty());
            assertTrue(validator.validate(new UpdateUserRequest(1L, 0L, "admin", null, null)).isEmpty());
            assertTrue(validator.validate(new UpdateUserRequest(1L, 0L, "admin", "a".repeat(12), null)).isEmpty());
            var fields = validator.validate(new UpdateUserRequest(0L, -1L, "bad user", "short", null)).stream().map((v) -> v.getPropertyPath().toString()).collect(Collectors.toSet());
            assertEquals(Set.of("id", "version", "username", "password"), fields);
        }
    }
}