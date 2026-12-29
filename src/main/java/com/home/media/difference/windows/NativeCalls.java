package com.home.media.difference.windows;

import com.home.media.common.exception.MediaException;
import com.home.media.difference.exception.LocationScanException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;

import static java.lang.foreign.ValueLayout.ADDRESS;

final class NativeCalls {
    private NativeCalls() {}

    static MemorySegment wideString(Arena arena, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_16LE);
        // Arena allocations are zero-filled, so the extra UTF-16 code unit terminates the string.
        MemorySegment result = arena.allocate(bytes.length + 2L, 2);
        result.asSlice(0, bytes.length).copyFrom(MemorySegment.ofArray(bytes));
        return result;
    }

    // COM interfaces start with a vtable pointer; each slot contains a native function address.
    static MethodHandle function(MemorySegment object, int slot, FunctionDescriptor descriptor) {
        MemorySegment table = object.reinterpret(ADDRESS.byteSize()).get(ADDRESS, 0)
                .reinterpret((slot + 1L) * ADDRESS.byteSize());
        MemorySegment pointer = table.getAtIndex(ADDRESS, slot);
        return WindowsNativeBindings.FUNCTIONS.computeIfAbsent(new WindowsNativeBindings.NativeFunction(pointer.address(), descriptor),
                key -> WindowsNativeBindings.LINKER.downcallHandle(pointer, descriptor));
    }

    static Object call(MethodHandle function, Object... arguments) {
        try {
            return function.invokeWithArguments(arguments);
        } catch (MediaException exception) {
            throw exception;
        } catch (Throwable exception) {
            throw new LocationScanException("Windows native call failed.", exception);
        }
    }

    static int callInt(MethodHandle function, Object... arguments) {
        return (int) call(function, arguments);
    }

    static void checkResult(int status, String operation) {
        // HRESULT failure is its sign bit; S_FALSE (1) is still a successful COM initialization.
        if (status < 0) {
            throw new LocationScanException(operation + " failed (HRESULT 0x" + Integer.toHexString(status) + ").");
        }
    }

}
