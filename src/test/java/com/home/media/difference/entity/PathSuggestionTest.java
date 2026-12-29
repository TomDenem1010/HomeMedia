package com.home.media.difference.entity;

import com.home.media.common.exception.InvalidMediaArgumentException;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathSuggestionTest {
    private PathSuggestion suggestion;

    @BeforeEach
    void setUp() {
        suggestion = new PathSuggestion("C:\\Media");
    }

    @Test
    void retainsPathWithInitialIdentityAndVersion() {
        assertEquals("C:\\Media", suggestion.getPath());
        assertNull(suggestion.getId());
        assertEquals(0, suggestion.getVersion());
    }

    @Test
    void mapsOnlyRequiredColumnsAndSupportsLongPaths() throws Exception {
        var fields = Arrays.stream(PathSuggestion.class.getDeclaredFields())
                .map(field -> field.getName()).collect(Collectors.toSet());
        assertEquals(Set.of("id", "path", "version"), fields);
        assertEquals("MEDIA_PATH_SUGGESTION", PathSuggestion.class.getAnnotation(Table.class).name());
        assertTrue(PathSuggestion.class.getDeclaredField("path").isAnnotationPresent(Lob.class));
        assertTrue(PathSuggestion.class.getDeclaredField("version").isAnnotationPresent(Version.class));
        String longPath = "C:\\" + "a".repeat(10_000);
        assertEquals(longPath, new PathSuggestion(longPath).getPath());
    }

    @Test
    void rejectsMissingOrBlankPaths() {
        assertThrows(InvalidMediaArgumentException.class, () -> new PathSuggestion(null));
        assertThrows(InvalidMediaArgumentException.class, () -> new PathSuggestion(" "));
    }
}