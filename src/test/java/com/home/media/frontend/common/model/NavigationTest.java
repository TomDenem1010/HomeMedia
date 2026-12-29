package com.home.media.frontend.common.model;

import com.home.media.auth.model.Authority;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavigationTest {
    private HashSet<Authority> source;
    private Navigation navigation;

    @BeforeEach
    void setUp() {
        source = new HashSet<>(Set.of(Authority.AUTH));
        navigation = new Navigation(source, "AUTH");
    }

    @Test
    void evaluatesEachPermissionIndependentlyAndCopiesInput() {
        source.clear();
        assertTrue(navigation.authAllowed());
        assertFalse(navigation.differenceAllowed());
        assertEquals("AUTH", navigation.activeSection());
        var difference = new Navigation(Set.of(Authority.DIFFERENCE), "DIFFERENCE");
        assertFalse(difference.authAllowed());
        assertTrue(difference.differenceAllowed());
        assertThrows(UnsupportedOperationException.class, () -> navigation.authorities().clear());
    }
}