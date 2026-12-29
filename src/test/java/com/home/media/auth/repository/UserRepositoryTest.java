package com.home.media.auth.repository;

import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class UserRepositoryTest {
    private Class<UserRepository> repositoryType;

    @BeforeEach
    void setUp() throws Exception {
        repositoryType = UserRepository.class;
    }

    @Test
    void locksAllUsersBeforeChangingAuthorities() throws Exception {
        var method = repositoryType.getMethod("findAllForUpdate");
        assertEquals(LockModeType.PESSIMISTIC_WRITE, method.getAnnotation(Lock.class).value());
    }

    @Test
    void loadsAuthoritiesWithAuthenticationLookup() throws Exception {
        var method = repositoryType.getMethod("findByUsername", String.class);
        assertArrayEquals(new String[]{"authorities"}, method.getAnnotation(EntityGraph.class).attributePaths());
    }
}