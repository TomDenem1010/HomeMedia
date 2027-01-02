package com.home.media.auth.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class AuthorityTest {
    private Authority[] authorities;

    @BeforeEach
    void setUp() throws Exception {
        authorities = Authority.values();
    }

    @Test
    void providesDescriptionsForEveryAssignablePermission() {
        assertArrayEquals(new Authority[]{Authority.AUTH, Authority.DIFFERENCE, Authority.VIDEO}, authorities);
        for (var authority : authorities) {
            assertFalse(authority.getDescription().isBlank());
            assertSame(authority, Authority.valueOf(authority.name()));
        }
    }
}