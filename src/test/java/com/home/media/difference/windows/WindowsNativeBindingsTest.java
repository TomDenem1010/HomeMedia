package com.home.media.difference.windows;

import java.lang.foreign.FunctionDescriptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class WindowsNativeBindingsTest {
    private FunctionDescriptor descriptor;
    private WindowsNativeBindings.NativeFunction key;

    @BeforeEach
    void setUp() throws Exception {
        descriptor = FunctionDescriptor.of(JAVA_INT, ADDRESS);
        key = new WindowsNativeBindings.NativeFunction(123, descriptor);
    }

    @Test
    void distinguishesCachedFunctionsByAddressAndAbiDescriptorWithoutLoadingLibraries() {
        assertEquals(key, new WindowsNativeBindings.NativeFunction(123, descriptor));
        assertNotEquals(key, new WindowsNativeBindings.NativeFunction(124, descriptor));
        assertNotEquals(key, new WindowsNativeBindings.NativeFunction(123, FunctionDescriptor.ofVoid(ADDRESS)));
    }
}