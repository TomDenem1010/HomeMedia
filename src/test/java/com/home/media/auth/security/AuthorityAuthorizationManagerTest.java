package com.home.media.auth.security;

import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AuthorityAuthorizationManagerTest {
    private UserRepository repository;
    private AuthorityAuthorizationManager manager;
    private Authentication authentication;
    private Authentication otherAuthentication;
    private Authentication unauthenticated;
    private AnonymousAuthenticationToken anonymous;
    private Map<Long, Set<Authority>> permissions;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        authentication = mock(Authentication.class);
        otherAuthentication = mock(Authentication.class);
        unauthenticated = mock(Authentication.class);
        manager = new AuthorityAuthorizationManager(repository, Authority.AUTH);
        var principal = new UserPrincipal(1L, "admin", "hash", List.of(new SimpleGrantedAuthority("AUTH")));
        var otherPrincipal = new UserPrincipal(2L, "admin", "other-hash", List.of());
        anonymous = new AnonymousAuthenticationToken("key", principal, List.of(new SimpleGrantedAuthority("ANONYMOUS")));
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(otherAuthentication.isAuthenticated()).thenReturn(true);
        when(otherAuthentication.getPrincipal()).thenReturn(otherPrincipal);
        permissions = new HashMap<>();
        permissions.put(1L, Set.of(Authority.AUTH));
        when(repository.hasAuthority(anyLong(), any(Authority.class))).thenAnswer(invocation -> {
            Long userId = invocation.getArgument(0);
            Authority authority = invocation.getArgument(1);
            return permissions.getOrDefault(userId, Set.of()).contains(authority);
        });
    }

    @Test
    void deniesMissingUnauthenticatedAndAnonymousSessionsWithoutLookup() {
        assertFalse(manager.authorize(() -> null, null).isGranted());
        assertFalse(manager.authorize(() -> unauthenticated, null).isGranted());
        assertFalse(manager.authorize(() -> anonymous, null).isGranted());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsLegacyPrincipalWithoutUsernameFallback() {
        when(authentication.getPrincipal()).thenReturn("admin");
        assertFalse(manager.authorize(() -> authentication, null).isGranted());
        verifyNoInteractions(repository);
        verify(authentication, never()).getName();
    }

    @Test
    void rereadsPermissionsAfterRevocationWithinSameSession() {
        assertTrue(manager.authorize(() -> authentication, null).isGranted());
        permissions.put(1L, Set.of());
        assertFalse(manager.authorize(() -> authentication, null).isGranted());
        verify(repository, times(2)).hasAuthority(1L, Authority.AUTH);
    }

    @Test
    void oldSessionDoesNotReceivePermissionsOfAccountReusingItsUsername() {
        permissions.put(1L, Set.of(Authority.DIFFERENCE));
        permissions.put(2L, Set.of(Authority.AUTH));
        assertFalse(manager.authorize(() -> authentication, null).isGranted());
        assertTrue(manager.authorize(() -> otherAuthentication, null).isGranted());
        verify(repository).hasAuthority(1L, Authority.AUTH);
        verify(repository).hasAuthority(2L, Authority.AUTH);
        verify(authentication, never()).getName();
    }

    @Test
    void deletedOriginalAccountCannotInheritReplacementAccountRights() {
        permissions.remove(1L);
        permissions.put(2L, Set.of(Authority.AUTH));
        assertFalse(manager.authorize(() -> authentication, null).isGranted());
        assertTrue(manager.authorize(() -> otherAuthentication, null).isGranted());
    }

    @Test
    void checksConfiguredAuthorityUsingPersistentIdentity() {
        var differenceManager = new AuthorityAuthorizationManager(repository, Authority.DIFFERENCE);
        permissions.put(1L, Set.of(Authority.DIFFERENCE));
        assertTrue(differenceManager.authorize(() -> authentication, null).isGranted());
        verify(repository).hasAuthority(1L, Authority.DIFFERENCE);
    }
}