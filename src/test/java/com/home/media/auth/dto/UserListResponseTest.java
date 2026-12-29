package com.home.media.auth.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserListResponseTest {
    private UserResponse user;
    private ArrayList<UserResponse> source;
    private UserListResponse response;

    @BeforeEach
    void setUp() {
        user = new UserResponse(1L, "admin", Set.of(), 0);
        source = new ArrayList<>(List.of(user));
        response = new UserListResponse(source);
    }

    @Test
    void copiesUsers() {
        source.clear();
        assertEquals(List.of(user), response.users());
        assertThrows(UnsupportedOperationException.class, () -> response.users().clear());
    }
}