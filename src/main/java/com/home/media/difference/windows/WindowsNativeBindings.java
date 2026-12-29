package com.home.media.difference.windows;

import com.home.media.difference.exception.LocationScanException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;

/** Lazy native bindings: local filesystem scans never load Windows libraries. */
final class WindowsNativeBindings {
    static final Linker LINKER = Linker.nativeLinker();
    static final ConcurrentHashMap<NativeFunction, MethodHandle> FUNCTIONS = new ConcurrentHashMap<>();
    // Global arenas keep DLL code loaded for delayed native callbacks throughout the JVM lifetime.
    private static final ConcurrentHashMap<String, SymbolLookup> LIBRARIES = new ConcurrentHashMap<>();
    private static final SymbolLookup OLE32 = systemLibrary("ole32.dll");
    private static final SymbolLookup OLEAUT32 = systemLibrary("oleaut32.dll");
    static final MethodHandle INITIALIZE = bind(OLE32, "CoInitializeEx", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));
    static final MethodHandle UNINITIALIZE = bind(OLE32, "CoUninitialize", FunctionDescriptor.ofVoid());
    static final MethodHandle CLASS_FROM_PROG_ID = bind(OLE32, "CLSIDFromProgID", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
    static final MethodHandle CLASS_FROM_STRING = bind(OLE32, "CLSIDFromString", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
    static final MethodHandle CREATE_INSTANCE = bind(OLE32, "CoCreateInstance", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS));
    static final MethodHandle ALLOCATE_STRING = bind(OLEAUT32, "SysAllocStringLen", FunctionDescriptor.of(ADDRESS, ADDRESS, JAVA_INT));
    static final MethodHandle FREE_STRING = bind(OLEAUT32, "SysFreeString", FunctionDescriptor.ofVoid(ADDRESS));
    static final MethodHandle STRING_LENGTH = bind(OLEAUT32, "SysStringLen", FunctionDescriptor.of(JAVA_INT, ADDRESS));
    static final MethodHandle CLEAR_VARIANT = bind(OLEAUT32, "VariantClear", FunctionDescriptor.of(JAVA_INT, ADDRESS));

    static SymbolLookup systemLibrary(String name) {
        return LIBRARIES.computeIfAbsent(name, library -> SymbolLookup.libraryLookup(
                Path.of(System.getenv("SystemRoot"), "System32", library), Arena.global()));
    }

    private static MethodHandle bind(SymbolLookup library, String name, FunctionDescriptor descriptor) {
        return LINKER.downcallHandle(library.find(name).orElseThrow(() -> new LocationScanException("The Windows library does not expose " + name + ".")), descriptor);
    }

    record NativeFunction(long address, FunctionDescriptor descriptor) {
    }
}