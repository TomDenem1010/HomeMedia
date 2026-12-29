package com.home.media.auth.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserAccessRequestTest {
    private UserAccessRequest request;

    @BeforeEach
    void setUp() {
        request = new UserAccessRequest(42L);
    }

    @Test
    void retainsStableUserId() {
        assertEquals(42L, request.userId());
    }

    @Test
    void requiresPositiveUserId() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertFalse(validator.validate(new UserAccessRequest(null)).isEmpty());
            assertFalse(validator.validate(new UserAccessRequest(0L)).isEmpty());
            assertFalse(validator.validate(new UserAccessRequest(-1L)).isEmpty());
            assertTrue(validator.validate(request).isEmpty());
        }
    }
}