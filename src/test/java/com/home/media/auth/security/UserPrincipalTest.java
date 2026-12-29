package com.home.media.auth.security;

import com.home.media.common.exception.InvalidMediaArgumentException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPrincipalTest {
    private List<GrantedAuthority> authorities;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        authorities = new ArrayList<>(List.of(new SimpleGrantedAuthority("AUTH")));
        principal = new UserPrincipal(42L, "admin", "encoded-password", authorities);
    }

    @Test
    void retainsIdentityAndCopiesAuthorities() {
        authorities.clear();
        assertEquals(42L, principal.getUserId());
        assertEquals("admin", principal.getUsername());
        assertEquals("encoded-password", principal.getPassword());
        assertEquals(List.of(new SimpleGrantedAuthority("AUTH")), principal.getAuthorities());
        assertThrows(UnsupportedOperationException.class, () -> principal.getAuthorities().clear());
        assertTrue(principal.isEnabled());
        assertTrue(principal.isAccountNonLocked());
        assertTrue(principal.isAccountNonExpired());
        assertTrue(principal.isCredentialsNonExpired());
    }

    @Test
    void identityUsesIdAcrossUsernameChangesAndReuse() {
        var renamed = new UserPrincipal(42L, "renamed-admin", "different-hash", List.of());
        var reusedName = new UserPrincipal(43L, "admin", "encoded-password", authorities);
        assertEquals(principal, renamed);
        assertEquals(principal.hashCode(), renamed.hashCode());
        assertNotEquals(principal, reusedName);
    }

    @Test
    void erasesPasswordWhenAuthenticationCredentialsAreCleared() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, "raw-password", authorities);
        authentication.eraseCredentials();
        assertNull(authentication.getCredentials());
        assertNull(principal.getPassword());
        assertEquals(42L, principal.getUserId());
        assertEquals("admin", principal.getUsername());
    }

    @Test
    void neverIncludesPasswordInDiagnosticOutput() {
        assertFalse(principal.toString().contains("encoded-password"));
        principal.eraseCredentials();
        assertFalse(principal.toString().contains("password"));
    }

    @Test
    void supportsSessionSerializationAfterCredentialsAreErased() throws Exception {
        principal.eraseCredentials();
        var bytes = new ByteArrayOutputStream();
        try (var output = new ObjectOutputStream(bytes)) {
            output.writeObject(principal);
        }
        try (var input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            var restored = assertInstanceOf(UserPrincipal.class, input.readObject());
            assertEquals(principal, restored);
            assertEquals("admin", restored.getUsername());
            assertEquals(principal.getAuthorities(), restored.getAuthorities());
            assertNull(restored.getPassword());
        }
    }

    @Test
    void rejectsMissingOrInvalidPersistentIdentity() {
        assertThrows(InvalidMediaArgumentException.class, () -> new UserPrincipal(null, "admin", "hash", authorities));
        assertThrows(InvalidMediaArgumentException.class, () -> new UserPrincipal(0L, "admin", "hash", authorities));
        assertThrows(InvalidMediaArgumentException.class, () -> new UserPrincipal(-1L, "admin", "hash", authorities));
    }
}