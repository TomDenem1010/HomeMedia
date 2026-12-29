package com.home.media.auth.service;

import com.home.media.auth.entity.User;
import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseUserDetailsServiceTest {
    private UserRepository repository;
    private DatabaseUserDetailsService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        service = new DatabaseUserDetailsService(repository);
    }

    @Test
    void normalizesUsernameAndMapsStoredCredentialsAndAuthorities() {
        when(repository.findByUsername("admin")).thenReturn(Optional.of(new User("admin", "encoded", Set.of(Authority.AUTH))));
        var details = service.loadUserByUsername("ADMIN");
        assertEquals("admin", details.getUsername());
        assertEquals("encoded", details.getPassword());
        assertEquals(List.of("AUTH"), details.getAuthorities().stream().map((a) -> a.getAuthority()).toList());
    }

    @Test
    void rejectsMissingUsernameWithGenericCredentialError() {
        assertEquals("Invalid username or password.", assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("missing")).getMessage());
    }
}