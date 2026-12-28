package com.home.media.difference.windows;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

/** Read-only IDispatch access through the JDK FFM API and Windows system libraries. */
public final class WindowsAutomation implements AutoCloseable {

    private static final int DISPATCH_METHOD = 1;
    private static final int DISPATCH_PROPERTYGET = 2;
    private static final int USER_LOCALE = 0x0400;
    private static final int VARIANT_DATA = 8;
    // Windows 64-bit VARIANT includes the two-pointer BRECORD member in its union.
    private static final MemoryLayout VARIANT = MemoryLayout.structLayout(
            JAVA_SHORT, MemoryLayout.paddingLayout(6), MemoryLayout.sequenceLayout(2, ADDRESS));
    private static final MemoryLayout DISPATCH_PARAMETERS = MemoryLayout.structLayout(
            ADDRESS, ADDRESS, JAVA_INT, JAVA_INT);
    private static final FunctionDescriptor REFERENCE_OPERATION = FunctionDescriptor.of(JAVA_INT, ADDRESS);
    private static final FunctionDescriptor GET_IDS = FunctionDescriptor.of(
            JAVA_INT, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS);
    private static final FunctionDescriptor INVOKE = FunctionDescriptor.of(
            JAVA_INT, ADDRESS, JAVA_INT, ADDRESS, JAVA_INT, JAVA_SHORT, ADDRESS, ADDRESS, ADDRESS, ADDRESS);

    private final Thread owner = Thread.currentThread();
    private final Arena arena = Arena.ofConfined();
    private final Set<Dispatch> objects = new LinkedHashSet<>();
    private final MemorySegment iidNull;
    private final Dispatch shell;
    private boolean closed;

    public WindowsAutomation() throws IOException {
        if (ADDRESS.byteSize() != 8 || !System.getProperty("os.name").startsWith("Windows")) {
            arena.close();
            throw new IOException("Phone scanning requires 64-bit Windows.");
        }
        boolean initialized = false;
        try {
            // A single-threaded COM apartment is owned by this platform thread.
            checkResult(callInt(Bindings.INITIALIZE, MemorySegment.NULL, 2), "CoInitializeEx");
            initialized = true;
            // WPD schedules delayed callbacks. Keep their code loaded after per-scan COM cleanup;
            // otherwise Windows can unload wpdshext.dll while a callback is still pending.
            Bindings.systemLibrary("wpdshext.dll");
            iidNull = arena.allocate(16, 4);
            MemorySegment classId = arena.allocate(16, 4);
            MemorySegment dispatchId = arena.allocate(16, 4);
            MemorySegment result = arena.allocate(ADDRESS);
            checkResult(callInt(Bindings.CLASS_FROM_PROG_ID, wideString(arena, "Shell.Application"), classId), "CLSIDFromProgID");
            checkResult(callInt(Bindings.CLASS_FROM_STRING,
                    wideString(arena, "{00020400-0000-0000-C000-000000000046}"), dispatchId), "CLSIDFromString");
            checkResult(callInt(Bindings.CREATE_INSTANCE, classId, MemorySegment.NULL, 5, dispatchId, result), "CoCreateInstance");
            shell = new Dispatch(result.get(ADDRESS, 0));
        } catch (IOException | RuntimeException | Error exception) {
            if (initialized) {
                try {
                    call(Bindings.UNINITIALIZE);
                } catch (IOException cleanup) {
                    exception.addSuppressed(cleanup);
                }
            }
            arena.close();
            throw exception;
        }
    }

    public Dispatch computer() throws IOException {
        checkThread();
        return shell.callObject("NameSpace", 17);
    }

    private Object invoke(Dispatch target, String member, int flags, Object... arguments) throws IOException {
        checkThread();
        if (target.closed) {
            throw new IOException("The Windows object has already been released.");
        }
        try (var temporary = Arena.ofConfined()) {
            MemorySegment names = temporary.allocate(ADDRESS);
            names.set(ADDRESS, 0, wideString(temporary, member));
            MemorySegment memberId = temporary.allocate(JAVA_INT);
            checkResult(callInt(function(target.pointer, 5, GET_IDS), target.pointer, iidNull, names,
                    1, USER_LOCALE, memberId), "GetIDsOfNames: " + member);

            MemorySegment parameters = temporary.allocate(DISPATCH_PARAMETERS);
            MemorySegment result = temporary.allocate(VARIANT);
            MemorySegment exceptionInfo = temporary.allocate(64, 8);
            MemorySegment argumentError = temporary.allocate(JAVA_INT);
            MemorySegment values = arguments.length == 0 ? MemorySegment.NULL
                    : temporary.allocate(VARIANT.byteSize() * arguments.length, VARIANT.byteAlignment());
            parameters.set(ADDRESS, 0, values);
            parameters.set(JAVA_INT, 16, arguments.length);
            try {
                for (int index = 0; index < arguments.length; index++) {
                    // Automation positional arguments are marshalled in reverse order.
                    writeArgument(values.asSlice(index * VARIANT.byteSize(), VARIANT.byteSize()),
                            arguments[arguments.length - index - 1], temporary);
                }
                int status = callInt(function(target.pointer, 6, INVOKE), target.pointer,
                        memberId.get(JAVA_INT, 0), iidNull, USER_LOCALE, (short) flags,
                        parameters, result, exceptionInfo, argumentError);
                checkResult(status, "Invoke: " + member);
                return readVariant(result);
            } finally {
                // VariantClear releases result BSTRs/interfaces and argument BSTRs.
                call(Bindings.CLEAR_VARIANT, result);
                for (int index = 0; index < arguments.length; index++) {
                    call(Bindings.CLEAR_VARIANT, values.asSlice(index * VARIANT.byteSize(), VARIANT.byteSize()));
                }
                freeExceptionStrings(exceptionInfo);
            }
        }
    }

    private void writeArgument(MemorySegment variant, Object value, Arena temporary) throws IOException {
        if (value instanceof Integer number) {
            variant.set(JAVA_SHORT, 0, (short) 3); // VT_I4
            variant.set(JAVA_INT, VARIANT_DATA, number);
        } else if (value instanceof String text) {
            MemorySegment bstr = (MemorySegment) call(Bindings.ALLOCATE_STRING, wideString(temporary, text), text.length());
            if (bstr.address() == 0) {
                throw new IOException("Windows could not allocate an Automation string.");
            }
            variant.set(JAVA_SHORT, 0, (short) 8); // VT_BSTR
            variant.set(ADDRESS, VARIANT_DATA, bstr);
        } else {
            throw new IOException("Unsupported Windows Automation argument.");
        }
    }

    private Object readVariant(MemorySegment variant) throws IOException {
        int type = Short.toUnsignedInt(variant.get(JAVA_SHORT, 0));
        return switch (type) {
            case 0, 1 -> null; // VT_EMPTY, VT_NULL
            case 2 -> variant.get(JAVA_SHORT, VARIANT_DATA);
            case 3, 22 -> variant.get(JAVA_INT, VARIANT_DATA);
            case 8 -> readString(variant.get(ADDRESS, VARIANT_DATA));
            case 9 -> {
                MemorySegment pointer = variant.get(ADDRESS, VARIANT_DATA);
                if (pointer.address() == 0) {
                    yield null;
                }
                call(function(pointer, 1, REFERENCE_OPERATION), pointer); // AddRef before VariantClear.
                yield new Dispatch(pointer);
            }
            case 11 -> variant.get(JAVA_SHORT, VARIANT_DATA) != 0;
            case 16 -> variant.get(JAVA_BYTE, VARIANT_DATA);
            case 17 -> Byte.toUnsignedInt(variant.get(JAVA_BYTE, VARIANT_DATA));
            case 18 -> Short.toUnsignedInt(variant.get(JAVA_SHORT, VARIANT_DATA));
            case 19, 23 -> Integer.toUnsignedLong(variant.get(JAVA_INT, VARIANT_DATA));
            case 20, 21 -> variant.get(JAVA_LONG, VARIANT_DATA);
            default -> throw new IOException("Unsupported Windows Automation value type: " + type);
        };
    }

    private String readString(MemorySegment bstr) throws IOException {
        if (bstr.address() == 0) {
            return "";
        }
        long length = Integer.toUnsignedLong(callInt(Bindings.STRING_LENGTH, bstr));
        return new String(bstr.reinterpret(Math.multiplyExact(length, 2)).toArray(JAVA_BYTE), StandardCharsets.UTF_16LE);
    }

    private void freeExceptionStrings(MemorySegment exceptionInfo) throws IOException {
        // EXCEPINFO owns three BSTR fields at these Windows 64-bit offsets.
        for (long offset : new long[]{8, 16, 24}) {
            MemorySegment text = exceptionInfo.get(ADDRESS, offset);
            if (text.address() != 0) {
                call(Bindings.FREE_STRING, text);
            }
        }
    }

    private static MemorySegment wideString(Arena arena, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_16LE);
        MemorySegment result = arena.allocate(bytes.length + 2L, 2);
        result.asSlice(0, bytes.length).copyFrom(MemorySegment.ofArray(bytes));
        return result;
    }

    private static MethodHandle function(MemorySegment object, int slot, FunctionDescriptor descriptor) {
        MemorySegment table = object.reinterpret(ADDRESS.byteSize()).get(ADDRESS, 0)
                .reinterpret((slot + 1L) * ADDRESS.byteSize());
        MemorySegment pointer = table.getAtIndex(ADDRESS, slot);
        return Bindings.FUNCTIONS.computeIfAbsent(new NativeFunction(pointer.address(), descriptor),
                key -> Bindings.LINKER.downcallHandle(pointer, descriptor));
    }

    private static Object call(MethodHandle function, Object... arguments) throws IOException {
        try {
            return function.invokeWithArguments(arguments);
        } catch (Error error) {
            throw error;
        } catch (Throwable exception) {
            throw new IOException("Windows native call failed.", exception);
        }
    }

    private static int callInt(MethodHandle function, Object... arguments) throws IOException {
        return (int) call(function, arguments);
    }

    private static void checkResult(int status, String operation) throws IOException {
        if (status < 0) {
            throw new IOException(operation + " failed (HRESULT 0x" + Integer.toHexString(status) + ").");
        }
    }

    private void checkThread() {
        if (Thread.currentThread() != owner || closed) {
            throw new IllegalStateException("Windows Automation must be used on its owning thread while open.");
        }
    }

    @Override
    public void close() throws IOException {
        checkThread();
        IOException failure = null;
        try {
            for (Dispatch object : new ArrayList<>(objects).reversed()) {
                try {
                    object.close();
                } catch (IOException exception) {
                    if (failure == null) {
                        failure = exception;
                    } else {
                        failure.addSuppressed(exception);
                    }
                }
            }
        } finally {
            try {
                call(Bindings.UNINITIALIZE);
            } finally {
                closed = true;
                arena.close();
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    public final class Dispatch implements AutoCloseable {
        private final MemorySegment pointer;
        private boolean closed;

        private Dispatch(MemorySegment pointer) {
            this.pointer = pointer;
            objects.add(this);
        }

        public Object call(String member, Object... arguments) throws IOException {
            return invoke(this, member, DISPATCH_METHOD, arguments);
        }

        public Dispatch callObject(String member, Object... arguments) throws IOException {
            return objectResult(call(member, arguments));
        }

        public Dispatch objectProperty(String member) throws IOException {
            return objectResult(invoke(this, member, DISPATCH_PROPERTYGET));
        }

        public String stringProperty(String member) throws IOException {
            Object value = invoke(this, member, DISPATCH_PROPERTYGET);
            if (value instanceof String text) {
                return text;
            }
            throw new IOException("Windows property is not a string: " + member);
        }

        public boolean booleanProperty(String member) throws IOException {
            Object value = invoke(this, member, DISPATCH_PROPERTYGET);
            if (value instanceof Boolean result) {
                return result;
            }
            throw new IOException("Windows property is not a boolean: " + member);
        }

        public int intProperty(String member) throws IOException {
            Object value = invoke(this, member, DISPATCH_PROPERTYGET);
            if (value instanceof Integer number) {
                return number;
            }
            throw new IOException("Windows property is not an integer: " + member);
        }

        private Dispatch objectResult(Object value) throws IOException {
            if (value == null || value instanceof Dispatch) {
                return (Dispatch) value;
            }
            throw new IOException("Windows did not return an Automation object.");
        }

        @Override
        public void close() throws IOException {
            checkThread();
            if (!closed) {
                try {
                    WindowsAutomation.call(function(pointer, 2, REFERENCE_OPERATION), pointer); // Release.
                } finally {
                    closed = true;
                    objects.remove(this);
                }
            }
        }
    }

    private record NativeFunction(long address, FunctionDescriptor descriptor) {
    }

    /** Lazy loading keeps local scans independent of the Windows native libraries. */
    private static final class Bindings {
        private static final Linker LINKER = Linker.nativeLinker();
        private static final ConcurrentHashMap<NativeFunction, MethodHandle> FUNCTIONS = new ConcurrentHashMap<>();
        private static final ConcurrentHashMap<String, SymbolLookup> LIBRARIES = new ConcurrentHashMap<>();
        private static final SymbolLookup OLE32 = systemLibrary("ole32.dll");
        private static final SymbolLookup OLEAUT32 = systemLibrary("oleaut32.dll");
        private static final MethodHandle INITIALIZE = bind(OLE32, "CoInitializeEx", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));
        private static final MethodHandle UNINITIALIZE = bind(OLE32, "CoUninitialize", FunctionDescriptor.ofVoid());
        private static final MethodHandle CLASS_FROM_PROG_ID = bind(OLE32, "CLSIDFromProgID", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
        private static final MethodHandle CLASS_FROM_STRING = bind(OLE32, "CLSIDFromString", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
        private static final MethodHandle CREATE_INSTANCE = bind(OLE32, "CoCreateInstance", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS));
        private static final MethodHandle ALLOCATE_STRING = bind(OLEAUT32, "SysAllocStringLen", FunctionDescriptor.of(ADDRESS, ADDRESS, JAVA_INT));
        private static final MethodHandle FREE_STRING = bind(OLEAUT32, "SysFreeString", FunctionDescriptor.ofVoid(ADDRESS));
        private static final MethodHandle STRING_LENGTH = bind(OLEAUT32, "SysStringLen", FunctionDescriptor.of(JAVA_INT, ADDRESS));
        private static final MethodHandle CLEAR_VARIANT = bind(OLEAUT32, "VariantClear", FunctionDescriptor.of(JAVA_INT, ADDRESS));

        private static SymbolLookup systemLibrary(String name) {
            // One retained reference per system DLL for the JVM lifetime, not one per scan.
            return LIBRARIES.computeIfAbsent(name, library -> SymbolLookup.libraryLookup(
                    Path.of(System.getenv("SystemRoot"), "System32", library), Arena.global()));
        }

        private static MethodHandle bind(SymbolLookup library, String name, FunctionDescriptor descriptor) {
            return LINKER.downcallHandle(library.find(name).orElseThrow(), descriptor);
        }
    }
}
