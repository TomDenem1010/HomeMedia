package com.home.media.difference.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathSuggestionRepositoryTest {
    private Class<PathSuggestionRepository> repositoryType;

    @BeforeEach
    void setUp() {
        repositoryType = PathSuggestionRepository.class;
    }

    @Test
    void serializesDuplicateChecksEvenWhenTableHasNoRows() throws Exception {
        var method = repositoryType.getMethod("lockForInsert");
        assertTrue(method.isAnnotationPresent(Modifying.class));
        var query = method.getAnnotation(Query.class);
        assertTrue(query.nativeQuery());
        assertEquals("LOCK TABLE MEDIA_PATH_SUGGESTION IN EXCLUSIVE MODE WAIT 5", query.value());
    }
}