package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.entity.PathSuggestion;
import com.home.media.difference.repository.PathSuggestionRepository;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PathSuggestionServiceTest {
    private PathSuggestionRepository repository;
    private PathSuggestionService service;
    private List<PathSuggestion> saved;

    @BeforeEach
    void setUp() {
        repository = mock(PathSuggestionRepository.class);
        service = new PathSuggestionService(repository);
        saved = new ArrayList<>();
        doAnswer(invocation -> {
            Iterable<PathSuggestion> additions = invocation.getArgument(0);
            additions.forEach(saved::add);
            return saved;
        }).when(repository).saveAll(any());
    }

    @Test
    void listsSharedHistoryInCaseInsensitiveAlphabeticalOrder() {
        when(repository.findAll()).thenReturn(List.of(
                new PathSuggestion("C:\\Zulu"), new PathSuggestion("C:\\beta"), new PathSuggestion("C:\\Alpha")));
        assertEquals(List.of("C:\\Alpha", "C:\\beta", "C:\\Zulu"), service.listPaths().paths());
    }

    @Test
    void remembersBothLocationsInsideSerializedDuplicateCheck() {
        service.remember(new ComparisonRequest("C:\\First", "D:\\Second"));
        assertEquals(List.of("C:\\First", "D:\\Second"), savedPaths());
        var order = inOrder(repository);
        order.verify(repository).lockForInsert();
        order.verify(repository).findAll();
        order.verify(repository).saveAll(any());
    }

    @Test
    void normalizesQuotesSeparatorsAndDuplicateInputCase() {
        service.remember(new ComparisonRequest("  \"C:/Media\"  ", "c:\\media"));
        assertEquals(List.of("C:\\Media"), savedPaths());
    }

    @Test
    void skipsExistingPathsWithoutUpdatingThem() {
        when(repository.findAll()).thenReturn(List.of(new PathSuggestion("C:\\Media")));
        service.remember(new ComparisonRequest("c:\\MEDIA", "\"C:/Media\""));
        assertTrue(saved.isEmpty());
        verify(repository, never()).saveAll(any());
    }

    @Test
    void swappingLocationsOnLaterSearchDoesNotCreateDuplicates() {
        when(repository.findAll()).thenAnswer(invocation -> new ArrayList<>(saved));
        service.remember(new ComparisonRequest("C:\\First", "D:\\Second"));
        service.remember(new ComparisonRequest("d:\\second", "c:\\first"));
        assertEquals(List.of("C:\\First", "D:\\Second"), savedPaths());
        verify(repository, times(1)).saveAll(any());
        verify(repository, times(2)).lockForInsert();
    }

    @Test
    void supportsLongUnicodePhoneAndNetworkLocations() {
        String longPath = "\\\\nas\\\u00c1rv\u00edzt\u0171r\u0151\\" + "a".repeat(10_000);
        String phone = "This PC\\Phone\\Internal shared storage\\Movies";
        service.remember(new ComparisonRequest(longPath, phone));
        assertEquals(List.of(longPath, phone), savedPaths());
    }

    @Test
    void doesNotPersistPathsThatBecomeEmptyAfterRemovingQuotes() {
        service.remember(new ComparisonRequest("\"\"", "\"  \""));
        verifyNoInteractions(repository);
    }

    @Test
    void skipsNullEmptyAndWhitespacePathsBeforeAccessingRepository() {
        service.remember(new ComparisonRequest(null, ""));
        service.remember(new ComparisonRequest(" ", "\t\n"));
        verifyNoInteractions(repository);
    }

    @Test
    void remembersValidPathWhileSkippingEmptyCandidate() {
        service.remember(new ComparisonRequest("\"  \"", "C:\\Media"));
        assertEquals(List.of("C:\\Media"), savedPaths());
    }

    private List<String> savedPaths() {
        return saved.stream().map(PathSuggestion::getPath).toList();
    }
}
