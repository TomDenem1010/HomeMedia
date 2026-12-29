package com.home.media.auth.service;

import com.home.media.auth.config.BootstrapProperties;
import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InitialUserInitializerTest {
    private UserRepository repository;
    private UserService service;
    private InitialUserInitializer initializer;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        service = mock(UserService.class);
        initializer = new InitialUserInitializer(repository, service, new BootstrapProperties("admin", "password"));
    }

    @Test
    void createsBootstrapAdministratorOnlyWhenDatabaseIsEmpty() {
        initializer.run(null);
        verify(service).createUser(new CreateUserRequest("admin", "password", Set.of(Authority.AUTH)));
    }

    @Test
    void leavesExistingUsersUnchanged() {
        when(repository.count()).thenReturn(1L);
        initializer.run(null);
        verifyNoInteractions(service);
    }
}