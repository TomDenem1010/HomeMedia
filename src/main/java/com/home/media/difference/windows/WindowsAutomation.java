package com.home.media.difference.windows;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import static com.home.media.difference.windows.NativeCalls.wideString;
import static com.home.media.difference.windows.NativeCalls.function;
import static com.home.media.difference.windows.NativeCalls.call;
import static com.home.media.difference.windows.NativeCalls.callInt;
import static com.home.media.difference.windows.NativeCalls.checkResult;
import static java.lang.foreign.ValueLayout.ADDRESS;

/** Owns one single-threaded COM apartment and all dispatch wrappers created within it. */
public final class WindowsAutomation implements AutoCloseable {

    private static final int DISPATCH_METHOD = 1;
    private static final int DISPATCH_PROPERTYGET = 2;
    private final Thread owner = Thread.currentThread();
    private final Arena arena = Arena.ofConfined();
    private final Set<Dispatch> objects = new LinkedHashSet<>();
    private final DispatchInvoker invoker;
    private final Dispatch shell;
    private boolean closed;

    public WindowsAutomation() throws IOException {
        if (ADDRESS.byteSize() != 8 || !System.getProperty("os.name").startsWith("Windows")) {
            arena.close();
            throw new IOException("Phone scanning requires 64-bit Windows.");
        }
        boolean initialized = false;
        try {
            // COINIT_APARTMENTTHREADED (2) binds COM initialization and cleanup to this OS thread.
            checkResult(callInt(WindowsNativeBindings.INITIALIZE, MemorySegment.NULL, 2), "CoInitializeEx");
            initialized = true;
            // WPD may invoke delayed callbacks after a scan. Unloading its DLL can crash the JVM.
            WindowsNativeBindings.systemLibrary("wpdshext.dll");
            invoker = new DispatchInvoker(arena.allocate(16, 4), new AutomationVariantCodec(Dispatch::new));
            shell = createShell();
        } catch (IOException | RuntimeException | Error exception) {
            cleanupFailedInitialization(initialized, exception);
            throw exception;
        }
    }

    private Dispatch createShell() throws IOException {
        MemorySegment classId = arena.allocate(16, 4);
        MemorySegment dispatchId = arena.allocate(16, 4);
        MemorySegment result = arena.allocate(ADDRESS);
        checkResult(callInt(WindowsNativeBindings.CLASS_FROM_PROG_ID,
                wideString(arena, "Shell.Application"), classId), "CLSIDFromProgID");
        checkResult(callInt(WindowsNativeBindings.CLASS_FROM_STRING,
                wideString(arena, "{00020400-0000-0000-C000-000000000046}"), dispatchId), "CLSIDFromString");
        // CLSCTX 5 allows in-process and local-server activation; the requested interface is IDispatch.
        checkResult(callInt(WindowsNativeBindings.CREATE_INSTANCE,
                classId, MemorySegment.NULL, 5, dispatchId, result), "CoCreateInstance");
        return new Dispatch(result.get(ADDRESS, 0));
    }

    private void cleanupFailedInitialization(boolean initialized, Throwable failure) {
        try {
            if (initialized) {
                call(WindowsNativeBindings.UNINITIALIZE);
            }
        } catch (IOException cleanup) {
            failure.addSuppressed(cleanup);
        } finally {
            arena.close();
        }
    }

    public Dispatch computer() throws IOException {
        checkThread();
        // Shell namespace 17 is This PC, including MTP devices that are not filesystem drives.
        return shell.callObject("NameSpace", 17);
    }

    private Object invoke(Dispatch target, String member, int flags, Object... arguments) throws IOException {
        checkThread();
        if (target.closed) {
            throw new IOException("The Windows object has already been released.");
        }
        return invoker.invoke(target.pointer, member, flags, arguments);
    }

    // COM pointers and the confined arena must only be used and released on their owning OS thread.
    private void checkThread() {
        if (Thread.currentThread() != owner || closed) {
            throw new IllegalStateException("Windows Automation must be used on its owning thread while open.");
        }
    }

    @Override
    public void close() throws IOException {
        checkThread();
        try {
            releaseDispatchObjects();
        } finally {
            try {
                call(WindowsNativeBindings.UNINITIALIZE);
            } finally {
                closed = true;
                arena.close();
            }
        }
    }

    private void releaseDispatchObjects() throws IOException {
        IOException failure = null;
        // Release children before their parents, and continue cleanup if one release fails.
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
                    // IUnknown vtable slot 2 is Release; each wrapper owns exactly one reference.
                    NativeCalls.call(function(pointer, 2, AutomationVariantCodec.REFERENCE_OPERATION), pointer);
                } finally {
                    closed = true;
                    objects.remove(this);
                }
            }
        }
    }

}
