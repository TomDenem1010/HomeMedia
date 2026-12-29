package com.home.media.auth.repository;

import com.home.media.auth.model.Authority;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void checksPermissionsByPersistentIdInsteadOfUsername() throws Exception {
        var method = repositoryType.getMethod("hasAuthority", Long.class, Authority.class);
        String query = method.getAnnotation(Query.class).value();
        assertTrue(query.contains("u.id = :userId"));
        assertFalse(query.contains("username"));
    }
}
