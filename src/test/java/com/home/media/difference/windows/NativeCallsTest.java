package com.home.media.difference.windows;

import com.home.media.difference.exception.LocationScanException;
import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeCallsTest {
    private Arena arena;
    private MethodHandle handle;

    @BeforeEach
    void setUp() throws Exception {
        arena = Arena.ofConfined();
        handle = MethodHandles.constant(int.class, 42);
    }

    @Test
    void writesNullTerminatedUtf16IncludingNonAsciiCharacters() {
        var value = NativeCalls.wideString(arena, "A\u00e9");
        assertEquals(6, value.byteSize());
        assertEquals("A\u00e9", new String(value.asSlice(0, 4).toArray(JAVA_BYTE), StandardCharsets.UTF_16LE));
        assertEquals(0, value.get(JAVA_SHORT, 4));
    }

    @Test
    void invokesJavaMethodHandlesWithoutNativeCode() throws Exception {
        assertEquals(42, NativeCalls.callInt(handle));
        assertEquals(42, NativeCalls.call(handle));
    }

    @Test
    void wrapsCheckedFailuresAndErrors() throws Exception {
        var checked = new IOException("failure");
        var checkedHandle = MethodHandles.throwException(Object.class, IOException.class).bindTo(checked);
        assertSame(checked, assertThrows(LocationScanException.class, () -> NativeCalls.call(checkedHandle)).getCause());
        var fatal = new AssertionError("fatal");
        var errorHandle = MethodHandles.throwException(Object.class, AssertionError.class).bindTo(fatal);
        assertSame(fatal, assertThrows(LocationScanException.class, () -> NativeCalls.call(errorHandle)).getCause());
    }

    @Test
    void onlyRejectsFailureHresults() {
        assertDoesNotThrow(() -> NativeCalls.checkResult(0, "operation"));
        assertDoesNotThrow(() -> NativeCalls.checkResult(1, "operation"));
        var failure = assertThrows(LocationScanException.class, () -> NativeCalls.checkResult(-2147467259, "Invoke"));
        assertTrue(failure.getMessage().contains("80004005"));
        assertTrue(failure.getMessage().contains("Invoke"));
    }

    @Test
    void preservesExistingMediaExceptionFromCallback() {
        var failure = new LocationScanException("Known native failure");
        var callback = MethodHandles.throwException(Object.class, LocationScanException.class).bindTo(failure);
        assertSame(failure, assertThrows(LocationScanException.class, () -> NativeCalls.call(callback)));
    }
    @AfterEach
    void tearDown() throws Exception {
        arena.close();
    }
}