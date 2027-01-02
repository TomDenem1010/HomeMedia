package com.home.media.frontend.auth.model;

import com.home.media.auth.model.Authority;
import com.home.media.frontend.common.model.FormError;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserFormPageTest {
    private HashSet<Authority> rights;
    private ArrayList<Authority> available;
    private ArrayList<FormError> errors;
    private UserFormPage page;

    @BeforeEach
    void setUp() {
        rights = new HashSet<>(Set.of(Authority.AUTH));
        available = new ArrayList<>(List.of(Authority.values()));
        errors = new ArrayList<>(List.of(new FormError("username", "Duplicate")));
        page = new UserFormPage(1L, 0L, "admin", rights, available, errors);
    }

    @Test
    void distinguishesCreateFromEditAndCopiesAllCollections() {
        rights.clear();
        available.clear();
        errors.clear();
        assertTrue(page.editing());
        assertFalse(new UserFormPage(null, null, "", Set.of(), List.of(), List.of()).editing());
        assertEquals(Set.of(Authority.AUTH), page.authorities());
        assertEquals(List.of(Authority.values()), page.availableAuthorities());
        assertEquals(1, page.errors().size());
        assertThrows(UnsupportedOperationException.class, () -> page.errors().clear());
        assertThrows(UnsupportedOperationException.class, () -> page.authorities().clear());
        assertThrows(UnsupportedOperationException.class, () -> page.availableAuthorities().clear());
    }
}