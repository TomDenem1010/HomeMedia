package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.ComparisonTimeoutException;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DifferenceServiceTest {
    private LocationScanner scanner;
    private DifferenceService service;
    private ComparisonExecutor executor;
    private PathSuggestionService suggestions;

    @BeforeEach
    void setUp() {
        scanner = mock(LocationScanner.class);
        executor = mock(ComparisonExecutor.class);
        suggestions = mock(PathSuggestionService.class);
        service = new DifferenceService(List.of(scanner), executor, suggestions);
        when(executor.execute(any())).thenAnswer(invocation -> {
            Callable<ComparisonResponse> operation = invocation.getArgument(0);
            return operation.call();
        });
    }

    @Test
    void rejectsUnsupportedLocationsBeforeScanningOnEveryPlatform() throws Exception {
        for (String path : List.of("unsupported", "\\\\?\\C:\\data", "\\\\.\\disk")) {
            var failure = assertThrows(ComparisonException.class,
                    () -> service.compare(new ComparisonRequest(path, "second")));
            assertEquals("firstPath", failure.getField());
        }
        verify(scanner, never()).scan(anyString(), any());
    }

    @Test
    void preservesNamedTimeoutWithoutStartingAnotherScan() {
        doThrow(new ComparisonTimeoutException(Duration.ofSeconds(30))).when(executor).execute(any());
        assertThrows(ComparisonTimeoutException.class,
                () -> service.compare(new ComparisonRequest("first", "second")));
        verifyNoInteractions(scanner);
    }

    @Test
    void remembersBothSubmittedPathsEvenWhenComparisonCannotScanThem() {
        var request = new ComparisonRequest("unsupported", "second");
        assertThrows(ComparisonException.class, () -> service.compare(request));
        verify(suggestions).remember(request);
    }
}
