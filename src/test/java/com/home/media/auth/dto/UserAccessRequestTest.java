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
    void setUp() throws Exception {
        request = new UserAccessRequest("admin");
    }

    @Test
    void retainsUsername() {
        assertEquals("admin", request.username());
    }

    @Test
    void rejectsBlankUsername() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertFalse(factory.getValidator().validate(new UserAccessRequest(" ")).isEmpty());
            assertTrue(factory.getValidator().validate(new UserAccessRequest("admin")).isEmpty());
        }
    }
}