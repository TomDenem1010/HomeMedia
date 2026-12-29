package com.home.media.difference.windows;

import java.io.IOException;
import java.lang.foreign.Arena;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AutomationVariantCodecTest {
    private AutomationVariantCodec.DispatchFactory factory;
    private AutomationVariantCodec codec;

    private MockedStatic<NativeCalls> calls;
    private WindowsAutomation.Dispatch dispatch;

    @BeforeEach
    void setUp() {
        factory = mock(AutomationVariantCodec.DispatchFactory.class);
        codec = new AutomationVariantCodec(factory);

        calls = mockStatic(NativeCalls.class);
        dispatch = mock(WindowsAutomation.Dispatch.class);
    }

    @Test
    void usesWin64VariantLayoutAndEncodesIntegers() throws Exception {
        assertEquals(24, AutomationVariantCodec.VARIANT.byteSize());
        assertEquals(8, AutomationVariantCodec.VARIANT.byteAlignment());
        try (var arena = Arena.ofConfined()) {
            var variant = arena.allocate(AutomationVariantCodec.VARIANT);
            codec.writeArgument(variant, 42, arena);
            assertEquals(3, variant.get(JAVA_SHORT, 0));
            assertEquals(42, codec.readVariant(variant));
            assertThrows(IOException.class, () -> codec.writeArgument(variant, true, arena));
        }
    }

    @Test
    void readsSupportedPrimitiveTypesAndUnsignedValues() throws Exception {
        try (var arena = Arena.ofConfined()) {
            var variant = arena.allocate(AutomationVariantCodec.VARIANT);
            for (int type : new int[]{0, 1}) {
                variant.set(JAVA_SHORT, 0, (short)type);
                assertNull(codec.readVariant(variant));
            }
            for (int type : new int[]{2, 3, 11, 16, 17, 18, 19, 20, 21, 22, 23}) {
                variant.fill((byte)0);
                variant.set(JAVA_SHORT, 0, (short)type);
                variant.set(JAVA_LONG, 8, -1L);
                Object expected = switch (type) {
                case 2 -> (short)-1;
                case 3, 22 -> -1;
                case 11 -> true;
                case 16 -> (byte)-1;
                case 17 -> 255;
                case 18 -> 65535;
                case 19, 23 -> 4294967295L;
                default -> -1L;
                };
                assertEquals(expected, codec.readVariant(variant), "VARTYPE " + type);
            }
            variant.set(JAVA_SHORT, 0, (short)999);
            assertThrows(IOException.class, () -> codec.readVariant(variant));
        }
    }

    @Test
    void retainsReturnedDispatchBeforeVariantCleanup() throws Exception {
        try (var arena = Arena.ofConfined()) {
            var variant = arena.allocate(AutomationVariantCodec.VARIANT);
            variant.set(JAVA_SHORT, 0, (short)9);
            assertNull(codec.readVariant(variant));
            var pointer = arena.allocate(8, 8);
            variant.set(ADDRESS, 8, pointer);
            when(factory.create(any())).thenReturn(dispatch);
            assertSame(dispatch, codec.readVariant(variant));
            calls.verify(() -> NativeCalls.function(any(), eq(1), eq(AutomationVariantCodec.REFERENCE_OPERATION)));
            verify(factory).create(any());
        }
    }

    @AfterEach
    void tearDown() {
        calls.close();

    }
}
