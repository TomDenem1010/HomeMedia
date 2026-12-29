package com.home.media.difference.windows;

import com.home.media.difference.exception.LocationScanException;
import java.lang.foreign.Arena;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;

class DispatchInvokerTest {
    private Arena arena;
    private AutomationVariantCodec codec;
    private DispatchInvoker invoker;
    private MockedStatic<NativeCalls> calls;

    @BeforeEach
    void setUp() {
        arena = Arena.ofConfined();
        codec = mock(AutomationVariantCodec.class);
        calls = mockStatic(NativeCalls.class);
        calls.when(() -> NativeCalls.wideString(any(), anyString())).thenCallRealMethod();
        invoker = new DispatchInvoker(arena.allocate(16, 4), codec);
    }

    @AfterEach
    void tearDown() {
        calls.close();
        arena.close();
    }

    @Test
    void reportsMemberLookupFailureBeforeAllocatingAutomationValues() {
        calls.when(() -> NativeCalls.callInt(any(), any(Object[].class))).thenReturn(0x80004005);
        calls.when(() -> NativeCalls.checkResult(anyInt(), anyString())).thenCallRealMethod();
        var failure = assertThrows(LocationScanException.class,
                () -> invoker.invoke(arena.allocate(8, 8), "Method", 1));
        assertTrue(failure.getMessage().contains("GetIDsOfNames: Method"));
        verifyNoInteractions(codec);
    }
}