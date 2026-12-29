package com.home.media.frontend.auth.model;

import com.home.media.auth.dto.UserResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserListPageTest {
    private UserResponse user;
    private ArrayList<UserResponse> source;
    private UserListPage page;

    @BeforeEach
    void setUp() {
        user = new UserResponse(1L, "admin", Set.of(), 0);
        source = new ArrayList<>(List.of(user));
        page = new UserListPage(source);
    }

    @Test
    void copiesUserList() {
        source.clear();
        assertEquals(List.of(user), page.users());
        assertThrows(UnsupportedOperationException.class, () -> page.users().clear());
    }
}