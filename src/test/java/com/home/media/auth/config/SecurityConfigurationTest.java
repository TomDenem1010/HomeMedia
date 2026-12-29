package com.home.media.auth.config;

import com.home.media.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.DefaultSecurityFilterChain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityConfigurationTest {
    private SecurityConfiguration configuration;
    private UserRepository repository;
    private HttpSecurity http;
    private DefaultSecurityFilterChain chain;

    @BeforeEach
    void setUp() {
        configuration = new SecurityConfiguration();
        repository = mock(UserRepository.class);
        http = mock(HttpSecurity.class, RETURNS_SELF);
        chain = mock(DefaultSecurityFilterChain.class);
    }

    @Test
    void encodesAndVerifiesPasswordsWithDelegatingEncoder() {
        var encoder = configuration.passwordEncoder();
        String encoded = encoder.encode("correct-password");
        assertTrue(encoded.startsWith("{pbkdf2}"));
        assertTrue(encoder.matches("correct-password", encoded));
        assertFalse(encoder.matches("wrong-password", encoded));
    }

    @Test
    void buildsFilterChainWithoutStartingSpring() throws Exception {
        when(http.build()).thenReturn(chain);
        assertSame(chain, configuration.securityFilterChain(http, repository));
        verify(http).authorizeHttpRequests(any());
        verify(http).formLogin(any());
        verify(http).logout(any());
    }
}