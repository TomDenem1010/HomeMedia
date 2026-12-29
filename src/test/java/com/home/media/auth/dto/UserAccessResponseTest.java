package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserAccessResponseTest {
    private HashSet<Authority> source;
    private UserAccessResponse response;

    @BeforeEach
    void setUp() {
        source = new HashSet<>(Set.of(Authority.AUTH));
        response = new UserAccessResponse(source);
    }

    @Test
    void copiesPermissions() {
        source.clear();
        assertEquals(Set.of(Authority.AUTH), response.authorities());
        assertThrows(UnsupportedOperationException.class, () -> response.authorities().clear());
    }
}