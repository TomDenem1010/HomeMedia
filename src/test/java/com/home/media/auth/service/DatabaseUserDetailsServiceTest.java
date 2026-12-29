package com.home.media.auth.service;

import com.home.media.auth.entity.User;
import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import com.home.media.auth.security.UserPrincipal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseUserDetailsServiceTest {
    private UserRepository repository;
    private DatabaseUserDetailsService service;
    private User storedUser;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        storedUser = mock(User.class);
        service = new DatabaseUserDetailsService(repository);
        when(storedUser.getId()).thenReturn(42L);
        when(storedUser.getUsername()).thenReturn("admin");
        when(storedUser.getPasswordHash()).thenReturn("encoded");
        when(storedUser.getAuthorities()).thenReturn(Set.of(Authority.AUTH));
    }

    @Test
    void normalizesUsernameAndMapsStoredIdCredentialsAndAuthorities() {
        when(repository.findByUsername("admin")).thenReturn(Optional.of(storedUser));
        var details = assertInstanceOf(UserPrincipal.class, service.loadUserByUsername("ADMIN"));
        assertEquals(42L, details.getUserId());
        assertEquals("admin", details.getUsername());
        assertEquals("encoded", details.getPassword());
        assertEquals(List.of("AUTH"), details.getAuthorities().stream().map(a -> a.getAuthority()).toList());
    }

    @Test
    void rejectsMissingUsernameWithGenericCredentialError() {
        assertEquals("Invalid username or password.", assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("missing")).getMessage());
    }
}