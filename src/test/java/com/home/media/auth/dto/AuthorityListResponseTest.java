package com.home.media.auth.dto;

import com.home.media.auth.model.Authority;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthorityListResponseTest {
    private ArrayList<Authority> source;
    private AuthorityListResponse result;

    @BeforeEach
    void setUp() {
        source = new ArrayList<>(List.of(Authority.AUTH));
        result = new AuthorityListResponse(source);
    }

    @Test
    void copiesAuthorities() {
        source.clear();
        assertEquals(List.of(Authority.AUTH), result.authorities());
        assertThrows(UnsupportedOperationException.class, () -> result.authorities().clear());
    }
}