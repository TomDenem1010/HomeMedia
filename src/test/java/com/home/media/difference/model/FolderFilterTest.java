package com.home.media.difference.model;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FolderFilterTest {
    private FolderFilter filter;

    @BeforeEach
    void setUp() throws Exception {
        filter = FolderFilter.all();
    }

    @Test
    void allAcceptsAnyFolder() {
        assertTrue(filter.includes("anything"));
    }

    @Test
    void matchingCopiesNamesAndOnlyIncludesMembers() {
        var names = new HashSet<>(Set.of("movies"));
        var filter = FolderFilter.matching(names);
        names.clear();
        assertTrue(filter.includes("movies"));
        assertFalse(filter.includes("other"));
        assertFalse(FolderFilter.matching(Set.of()).includes("movies"));
        assertThrows(UnsupportedOperationException.class, () -> filter.names().clear());
    }
}