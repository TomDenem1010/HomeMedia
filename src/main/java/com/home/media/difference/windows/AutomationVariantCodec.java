package com.home.media.difference.windows;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;
import static com.home.media.difference.windows.NativeCalls.wideString;
import static com.home.media.difference.windows.NativeCalls.function;
import static com.home.media.difference.windows.NativeCalls.call;
import static com.home.media.difference.windows.NativeCalls.callInt;

/** Converts Java values to Win64 VARIANTs and copies native results into Java-owned values. */
final class AutomationVariantCodec {
    private static final int VARIANT_DATA = 8;
    static final FunctionDescriptor REFERENCE_OPERATION = FunctionDescriptor.of(JAVA_INT, ADDRESS);

    // Win64 VARIANT is 24 bytes: the union must also fit the two-pointer BRECORD member.
    static final MemoryLayout VARIANT = MemoryLayout.structLayout(
            JAVA_SHORT, MemoryLayout.paddingLayout(6), MemoryLayout.sequenceLayout(2, ADDRESS));

    @FunctionalInterface
    interface DispatchFactory {
        WindowsAutomation.Dispatch create(MemorySegment pointer);
    }

    private final DispatchFactory dispatchFactory;

    AutomationVariantCodec(DispatchFactory dispatchFactory) {
        this.dispatchFactory = dispatchFactory;
    }

    void writeArgument(MemorySegment variant, Object value, Arena temporary) throws IOException {
        if (value instanceof Integer number) {
            variant.set(JAVA_SHORT, 0, (short) 3);
            variant.set(JAVA_INT, VARIANT_DATA, number);
        } else if (value instanceof String text) {
            MemorySegment bstr = (MemorySegment) call(WindowsNativeBindings.ALLOCATE_STRING, wideString(temporary, text), text.length());
            if (bstr.address() == 0) {
                throw new IOException("Windows could not allocate an Automation string.");
            }
            variant.set(JAVA_SHORT, 0, (short) 8);
            variant.set(ADDRESS, VARIANT_DATA, bstr);
        } else {
            throw new IOException("Unsupported Windows Automation argument.");
        }
    }

    Object readVariant(MemorySegment variant) throws IOException {
        int type = Short.toUnsignedInt(variant.get(JAVA_SHORT, 0));
        return switch (type) {
            case 0, 1 -> null; // VT_EMPTY and VT_NULL contain no value.
            case 2 -> variant.get(JAVA_SHORT, VARIANT_DATA);
            case 3, 22 -> variant.get(JAVA_INT, VARIANT_DATA);
            case 8 -> readString(variant.get(ADDRESS, VARIANT_DATA));
            case 9 -> retainDispatch(variant.get(ADDRESS, VARIANT_DATA));
            case 11 -> variant.get(JAVA_SHORT, VARIANT_DATA) != 0;
            case 16 -> variant.get(JAVA_BYTE, VARIANT_DATA);
            case 17 -> Byte.toUnsignedInt(variant.get(JAVA_BYTE, VARIANT_DATA));
            case 18 -> Short.toUnsignedInt(variant.get(JAVA_SHORT, VARIANT_DATA));
            case 19, 23 -> Integer.toUnsignedLong(variant.get(JAVA_INT, VARIANT_DATA));
            case 20, 21 -> variant.get(JAVA_LONG, VARIANT_DATA);
            default -> throw new IOException("Unsupported Windows Automation value type: " + type);
        };
    }

    private WindowsAutomation.Dispatch retainDispatch(MemorySegment pointer) throws IOException {
        if (pointer.address() == 0) {
            return null;
        }
        // IUnknown vtable slot 1 is AddRef. VariantClear will release the original result reference.
        call(function(pointer, 1, REFERENCE_OPERATION), pointer);
        return dispatchFactory.create(pointer);
    }

    private String readString(MemorySegment bstr) throws IOException {
        if (bstr.address() == 0) {
            return "";
        }
        long length = Integer.toUnsignedLong(callInt(WindowsNativeBindings.STRING_LENGTH, bstr));
        return new String(bstr.reinterpret(Math.multiplyExact(length, 2)).toArray(JAVA_BYTE), StandardCharsets.UTF_16LE);
    }

    void freeExceptionStrings(MemorySegment exceptionInfo) throws IOException {
        // EXCEPINFO owns source, description and help-file BSTRs at these Win64 offsets.
        for (long offset : new long[]{8, 16, 24}) {
            MemorySegment text = exceptionInfo.get(ADDRESS, offset);
            if (text.address() != 0) {
                call(WindowsNativeBindings.FREE_STRING, text);
            }
        }
    }

}
