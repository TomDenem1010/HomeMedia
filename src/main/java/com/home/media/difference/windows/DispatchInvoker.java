package com.home.media.difference.windows;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;

import static com.home.media.difference.windows.AutomationVariantCodec.VARIANT;
import static com.home.media.difference.windows.NativeCalls.wideString;
import static com.home.media.difference.windows.NativeCalls.function;
import static com.home.media.difference.windows.NativeCalls.call;
import static com.home.media.difference.windows.NativeCalls.callInt;
import static com.home.media.difference.windows.NativeCalls.checkResult;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

/** Resolves member names and invokes IDispatch methods with call-scoped native memory. */
final class DispatchInvoker {
    private static final int USER_LOCALE = 0x0400;
    private static final int GET_IDS_SLOT = 5;
    private static final int INVOKE_SLOT = 6;
    private static final MemoryLayout DISPATCH_PARAMETERS = MemoryLayout.structLayout(
            ADDRESS, ADDRESS, JAVA_INT, JAVA_INT);
    private static final FunctionDescriptor GET_IDS = FunctionDescriptor.of(
            JAVA_INT, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS);
    private static final FunctionDescriptor INVOKE = FunctionDescriptor.of(
            JAVA_INT, ADDRESS, JAVA_INT, ADDRESS, JAVA_INT, JAVA_SHORT, ADDRESS, ADDRESS, ADDRESS, ADDRESS);

    private final MemorySegment iidNull;
    private final AutomationVariantCodec codec;

    DispatchInvoker(MemorySegment iidNull, AutomationVariantCodec codec) {
        this.iidNull = iidNull;
        this.codec = codec;
    }

    Object invoke(MemorySegment pointer, String member, int flags, Object... arguments) throws IOException {
        try (var temporary = Arena.ofConfined()) {
            int memberId = resolveMemberId(pointer, member, temporary);
            InvocationMemory memory = InvocationMemory.allocate(temporary, arguments.length);
            try {
                writeArguments(memory, arguments, temporary);
                invokeMember(pointer, memberId, flags, memory, member);
                return codec.readVariant(memory.result());
            } finally {
                clearAutomationValues(memory);
            }
        }
    }

    private int resolveMemberId(MemorySegment pointer, String member, Arena temporary) throws IOException {
        MemorySegment names = temporary.allocate(ADDRESS);
        names.set(ADDRESS, 0, wideString(temporary, member));
        MemorySegment memberId = temporary.allocate(JAVA_INT);
        checkResult(callInt(function(pointer, GET_IDS_SLOT, GET_IDS), pointer, iidNull, names,
                1, USER_LOCALE, memberId), "GetIDsOfNames: " + member);
        return memberId.get(JAVA_INT, 0);
    }

    private void writeArguments(InvocationMemory memory, Object[] arguments, Arena temporary) throws IOException {
        // DISPPARAMS stores positional arguments in reverse order, unlike the Java call site.
        for (int index = 0; index < arguments.length; index++) {
            codec.writeArgument(memory.argument(index), arguments[arguments.length - index - 1], temporary);
        }
    }

    private void invokeMember(MemorySegment pointer, int memberId, int flags,
                              InvocationMemory memory, String member) throws IOException {
        int status = callInt(function(pointer, INVOKE_SLOT, INVOKE), pointer,
                memberId, iidNull, USER_LOCALE, (short) flags,
                memory.parameters(), memory.result(), memory.exceptionInfo(), memory.argumentError());
        checkResult(status, "Invoke: " + member);
    }

    private void clearAutomationValues(InvocationMemory memory) throws IOException {
        // Closing the arena only frees its buffers. BSTRs and COM references need VariantClear too.
        call(WindowsNativeBindings.CLEAR_VARIANT, memory.result());
        for (int index = 0; index < memory.argumentCount(); index++) {
            call(WindowsNativeBindings.CLEAR_VARIANT, memory.argument(index));
        }
        codec.freeExceptionStrings(memory.exceptionInfo());
    }

    private record InvocationMemory(MemorySegment parameters, MemorySegment result,
                                    MemorySegment exceptionInfo, MemorySegment argumentError,
                                    MemorySegment arguments, int argumentCount) {
        static InvocationMemory allocate(Arena arena, int argumentCount) {
            MemorySegment arguments = argumentCount == 0 ? MemorySegment.NULL
                    : arena.allocate(VARIANT.byteSize() * argumentCount, VARIANT.byteAlignment());
            MemorySegment parameters = arena.allocate(DISPATCH_PARAMETERS);
            parameters.set(ADDRESS, 0, arguments);
            // Win64 DISPPARAMS: two pointers followed by argument and named-argument counts.
            parameters.set(JAVA_INT, 16, argumentCount);
            return new InvocationMemory(parameters, arena.allocate(VARIANT), arena.allocate(64, 8),
                    arena.allocate(JAVA_INT), arguments, argumentCount);
        }

        MemorySegment argument(int index) {
            return arguments.asSlice(index * VARIANT.byteSize(), VARIANT.byteSize());
        }
    }
}