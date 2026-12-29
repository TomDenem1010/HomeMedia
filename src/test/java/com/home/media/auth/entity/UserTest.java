package com.home.media.auth.entity;

import com.home.media.auth.model.Authority;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserTest {
    private HashSet<Authority> source;
    private User user;

    @BeforeEach
    void setUp() {
        source = new HashSet<>(Set.of(Authority.AUTH));
        user = new User("admin", "hash", source);
    }

    @Test
    void copiesPermissionsAtConstruction() {
        source.clear();
        assertEquals(Set.of(Authority.AUTH), user.getAuthorities());
        assertThrows(UnsupportedOperationException.class, () -> user.getAuthorities().clear());
    }

    @Test
    void retainsPasswordWhenNullAndReplacesOtherFields() {
        user.update("reader", null, Set.of(Authority.DIFFERENCE));
        assertEquals("reader", user.getUsername());
        assertEquals("hash", user.getPasswordHash());
        assertEquals(Set.of(Authority.DIFFERENCE), user.getAuthorities());
    }

    @Test
    void replacesPasswordWhenProvided() {
        user.update("admin", "new", Set.of());
        assertEquals("new", user.getPasswordHash());
    }
}