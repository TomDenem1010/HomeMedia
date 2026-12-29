package com.home.media.frontend.auth.controller;

import com.home.media.auth.controller.UserController;
import com.home.media.auth.dto.AuthorityListResponse;
import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.dto.UpdateUserRequest;
import com.home.media.auth.dto.UserListResponse;
import com.home.media.auth.dto.UserLookup;
import com.home.media.auth.dto.UserResponse;
import com.home.media.auth.exception.UserManagementException;
import com.home.media.auth.model.Authority;
import com.home.media.frontend.auth.model.UserFormPage;
import com.home.media.frontend.auth.model.UserListPage;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.servlet.ModelAndView;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthPageControllerTest {
    private UserController users;
    private BindingResult binding;
    private AuthPageController controller;
    private CreateUserRequest create;
    private UpdateUserRequest update;

    @BeforeEach
    void setUp() {
        users = mock(UserController.class);
        binding = mock(BindingResult.class);
        controller = new AuthPageController(users);
        create = new CreateUserRequest("admin", "password", Set.of(Authority.AUTH));
        update = new UpdateUserRequest(1L, 3L, "admin", "", Set.of(Authority.AUTH));
    }

    @Test
    void rendersUserList() {
        var user = new UserResponse(1L, "admin", Set.of(), 0);
        when(users.listUsers()).thenReturn(new UserListResponse(List.of(user)));
        var view = controller.list();
        assertEquals("auth/users", view.getViewName());
        assertEquals(List.of(user), ((UserListPage)view.getModel().get("page")).users());
    }

    @Test
    void rendersCreationFormWithNoPermissionsSelectedAndEnumAuthoritiesAvailable() {
        stubAuthorities();
        var page = page(controller.newUser());
        assertFalse(page.editing());
        assertTrue(page.authorities().isEmpty());
        assertEquals(List.of(Authority.values()), page.availableAuthorities());
    }

    @Test
    void rendersEditFormWithVersion() {
        stubAuthorities();
        when(users.getUser(new UserLookup(1L))).thenReturn(new UserResponse(1L, "admin", Set.of(Authority.AUTH), 3));
        var page = page(controller.editUser(new UserLookup(1L)));
        assertTrue(page.editing());
        assertEquals(3L, page.version());
        assertEquals("admin", page.username());
    }

    @Test
    void redirectsAfterSuccessfulCreateAndUpdate() {
        assertEquals("redirect:/auth?created", controller.create(create, binding).getViewName());
        assertEquals("redirect:/auth?updated", controller.update(update, binding).getViewName());
        verify(users).createUser(create);
        verify(users).updateUser(update);
    }

    @Test
    void displaysValidationErrorsWithoutInvokingMutation() {
        stubAuthorities();
        when(binding.getFieldErrors()).thenReturn(List.of(new FieldError("request", "username", "Invalid username")));
        assertEquals("Invalid username", page(controller.create(create, binding)).errors().getFirst().message());
        assertEquals("Invalid username", page(controller.update(update, binding)).errors().getFirst().message());
        verify(users, never()).createUser(any());
        verify(users, never()).updateUser(any());
    }

    @Test
    void convertsBindingFailureToSafeErrorMessage() {
        stubAuthorities();
        when(binding.getFieldErrors()).thenReturn(List.of(new FieldError("request", "id", "bad", true, null, null, "internal error")));
        assertEquals("Invalid value for id.", page(controller.update(update, binding)).errors().getFirst().message());
    }

    @Test
    void displaysDomainFailuresAndRetainsFormState() {
        stubAuthorities();
        when(users.createUser(create)).thenThrow(new UserManagementException("username", "Duplicate"));
        when(users.updateUser(update)).thenThrow(new UserManagementException(null, "Conflict"));
        assertEquals("Duplicate", page(controller.create(create, binding)).errors().getFirst().message());
        var page = page(controller.update(update, binding));
        assertEquals("Conflict", page.errors().getFirst().message());
        assertNull(page.errors().getFirst().field());
        assertEquals(3L, page.version());
        assertEquals("admin", page.username());
    }

    private void stubAuthorities() {
        when(users.listAuthorities()).thenReturn(new AuthorityListResponse(List.of(Authority.values())));
    }

    private UserFormPage page(ModelAndView view) {
        assertEquals("auth/user-form", view.getViewName());
        return (UserFormPage)view.getModel().get("page");
    }
}
