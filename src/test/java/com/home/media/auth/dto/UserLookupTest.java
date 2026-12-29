package com.home.media.auth.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserLookupTest {
    private UserLookup lookup;

    @BeforeEach
    void setUp() throws Exception {
        lookup = new UserLookup(42L);
    }

    @Test
    void retainsIdentifier() {
        assertEquals(42L, lookup.id());
    }

    @Test
    void requiresPositiveIdentifier() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertFalse(validator.validate(new UserLookup(null)).isEmpty());
            assertFalse(validator.validate(new UserLookup(0L)).isEmpty());
            assertTrue(validator.validate(new UserLookup(1L)).isEmpty());
        }
    }
}