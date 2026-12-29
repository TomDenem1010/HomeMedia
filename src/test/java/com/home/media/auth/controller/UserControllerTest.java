package com.home.media.auth.controller;

import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.dto.UpdateUserRequest;
import com.home.media.auth.dto.UserAccessRequest;
import com.home.media.auth.dto.UserAccessResponse;
import com.home.media.auth.dto.UserLookup;
import com.home.media.auth.dto.UserResponse;
import com.home.media.auth.model.Authority;
import com.home.media.auth.service.UserService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserControllerTest {
    private UserService service;
    private UserController controller;

    @BeforeEach
    void setUp() {
        service = mock(UserService.class);
        controller = new UserController(service);
    }

    @Test
    void delegatesEveryOperationAndWrapsListsInRecords() {
        var user = new UserResponse(1L, "admin", Set.of(Authority.AUTH), 0);
        var accessRequest = new UserAccessRequest("admin");
        var access = new UserAccessResponse(user.authorities());
        var lookup = new UserLookup(1L);
        var create = new CreateUserRequest("admin", "password", user.authorities());
        var update = new UpdateUserRequest(1L, 0L, "admin", "", user.authorities());
        when(service.listUsers()).thenReturn(List.of(user));
        when(service.listAuthorities()).thenReturn(List.of(Authority.values()));
        when(service.getAccess(accessRequest)).thenReturn(access);
        when(service.getUser(lookup)).thenReturn(user);
        when(service.createUser(create)).thenReturn(user);
        when(service.updateUser(update)).thenReturn(user);
        assertEquals(List.of(user), controller.listUsers().users());
        assertEquals(List.of(Authority.values()), controller.listAuthorities().authorities());
        assertSame(access, controller.getAccess(accessRequest));
        assertSame(user, controller.getUser(lookup));
        assertSame(user, controller.createUser(create));
        assertSame(user, controller.updateUser(update));
        verify(service).createUser(create);
        verify(service).updateUser(update);
    }
}