package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.exception.ComparisonException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class DifferenceServiceTest {
    private LocationScanner scanner;
    private DifferenceService service;

    @BeforeEach
    void setUp() {
        scanner = mock(LocationScanner.class);
        service = new DifferenceService(List.of(scanner));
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
}