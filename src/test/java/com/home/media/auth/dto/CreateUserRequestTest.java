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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateUserRequestTest {
    private HashSet<Authority> source;
    private CreateUserRequest request;

    @BeforeEach
    void setUp() {
        source = new HashSet<>(Set.of(Authority.AUTH));
        request = new CreateUserRequest("admin", "sensitive-password", source);
    }

    @Test
    void copiesAuthoritiesAndRedactsPassword() {
        source.clear();
        assertEquals(Set.of(Authority.AUTH), request.authorities());
        assertThrows(UnsupportedOperationException.class, () -> request.authorities().clear());
        assertFalse(request.toString().contains("sensitive-password"));
        assertEquals("admin", request.username());
    }

    @Test
    void defaultsMissingAuthoritiesToEmpty() {
        assertTrue(new CreateUserRequest("admin", "password", null).authorities().isEmpty());
    }

    @Test
    void validatesUsernameAndPasswordBoundariesWithoutSpring() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(new CreateUserRequest("admin", "a".repeat(12), null)).isEmpty());
            assertTrue(validator.validate(new CreateUserRequest("a".repeat(50), "a".repeat(128), null)).isEmpty());
            var fields = validator.validate(new CreateUserRequest("a", "short", null)).stream().map((v) -> v.getPropertyPath().toString()).collect(Collectors.toSet());
            assertEquals(Set.of("username", "password"), fields);
            assertFalse(validator.validate(new CreateUserRequest("a".repeat(51), "a".repeat(129), null)).isEmpty());
        }
    }
}