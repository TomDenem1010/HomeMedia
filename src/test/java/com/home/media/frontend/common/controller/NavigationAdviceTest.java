package com.home.media.frontend.common.controller;

import com.home.media.auth.controller.UserController;
import com.home.media.auth.dto.UserAccessRequest;
import com.home.media.auth.dto.UserAccessResponse;
import com.home.media.auth.model.Authority;
import com.home.media.auth.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NavigationAdviceTest {
    private UserController users;
    private HttpServletRequest request;
    private NavigationAdvice advice;
    private Authentication authentication;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        users = mock(UserController.class);
        request = mock(HttpServletRequest.class);
        advice = new NavigationAdvice(users);
        authentication = mock(Authentication.class);
        principal = new UserPrincipal(42L, "admin", "hash", List.of());
    }

    @Test
    void hidesMenuForMissingUnauthenticatedAndAnonymousUsers() {
        assertTrue(advice.navigation(null, request).authorities().isEmpty());
        assertTrue(advice.navigation(authentication, request).authorities().isEmpty());
        var anonymous = new AnonymousAuthenticationToken("key", "anonymous", List.of(new SimpleGrantedAuthority("ANONYMOUS")));
        assertTrue(advice.navigation(anonymous, request).authorities().isEmpty());
        verifyNoInteractions(users, request);
    }

    @Test
    void refreshesDatabasePermissionsAndSelectsCurrentSection() {
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(users.getAccess(new UserAccessRequest(42L))).thenReturn(new UserAccessResponse(Set.of(Authority.DIFFERENCE)));
        for (String path : List.of("/auth/users/1", "/difference", "/")) {
            when(request.getServletPath()).thenReturn(path);
            var navigation = advice.navigation(authentication, request);
            assertTrue(navigation.differenceAllowed());
            assertFalse(navigation.authAllowed());
            assertEquals(path.startsWith("/auth") ? "AUTH" : path.startsWith("/difference") ? "DIFFERENCE" : "", navigation.activeSection());
        }
        verify(users, times(3)).getAccess(new UserAccessRequest(42L));
    }
    @Test
    void ignoresLegacyPrincipalInsteadOfLookingUpReusedUsername() {
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn("admin");
        assertTrue(advice.navigation(authentication, request).authorities().isEmpty());
        verifyNoInteractions(users, request);
    }

    @Test
    void usesStableIdEvenWhenSessionUsernameHasBeenReassigned() {
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(users.getAccess(new UserAccessRequest(42L))).thenReturn(new UserAccessResponse(Set.of()));
        when(request.getServletPath()).thenReturn("/auth");
        assertFalse(advice.navigation(authentication, request).authAllowed());
        verify(users).getAccess(new UserAccessRequest(42L));
        verify(authentication, never()).getName();
    }}