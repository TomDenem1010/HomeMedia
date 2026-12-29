package com.home.media.frontend.common.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FormErrorTest {
    private FormError error;

    @BeforeEach
    void setUp() {
        error = new FormError("username", "Duplicate");
    }

    @Test
    void representsFieldAndGlobalErrors() {
        assertEquals("username", error.field());
        assertEquals("Duplicate", error.message());
        assertNull(new FormError(null, "Conflict").field());
    }
}