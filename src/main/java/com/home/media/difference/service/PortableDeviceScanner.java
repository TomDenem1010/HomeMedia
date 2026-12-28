package com.home.media.difference.service;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.dto.ScanIssue;
import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.windows.WindowsAutomation;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.lang.foreign.ValueLayout;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Phone metadata scanning through Java FFM; no scripts, child processes or third-party bindings. */
@Component
public class PortableDeviceScanner implements LocationScanner {

    private static final Duration SCAN_TIMEOUT = Duration.ofMinutes(30);
    private static final int PATH_RESOLUTION_ATTEMPTS = 4;

    // COM apartments must remain on one OS thread, including all resource cleanup.
    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("phone-metadata-", 0).factory());

    @Override
    public boolean supports(String location) {
        return location.regionMatches(true, 0, "This PC\\", 0, "This PC\\".length())
                || location.regionMatches(true, 0, "Ez a g\u00e9p\\", 0, "Ez a g\u00e9p\\".length());
    }

    @Override
    public String accessFailureMessage() {
        return "Cannot scan this phone location. Unlock the phone, enable File transfer (MTP), keep it connected, and check the folder path.";
    }

    @Override
    public DirectorySnapshot scan(String location, FolderFilter filter) throws IOException {
        if (!System.getProperty("os.name").startsWith("Windows") || ValueLayout.ADDRESS.byteSize() != 8) {
            throw new IOException("Phone scanning requires 64-bit Windows.");
        }
        var result = executor.submit(() -> scanOnComThread(location, filter));
        try {
            return result.get(SCAN_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            result.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("The phone scan was interrupted.", exception);
        } catch (TimeoutException exception) {
            result.cancel(true);
            throw new IOException("The phone scan timed out.", exception);
        } catch (ExecutionException exception) {
            throw new IOException("The phone metadata could not be read.", exception.getCause());
        }
    }

    @PreDestroy
    public void close() {
        executor.shutdownNow();
    }

    private DirectorySnapshot scanOnComThread(String location, FolderFilter filter) throws IOException {
        try (var windows = new WindowsAutomation()) {
            String[] parts = pathParts(location);
            var state = new ScanState();
            state.pending.add(new FolderFrame(resolveFolder(windows, parts), parts[parts.length - 1], location));
            while (!state.pending.isEmpty()) {
                checkInterrupted();
                FolderFrame frame = state.pending.removeLast();
                state.folderNames.add(frame.name().toLowerCase(Locale.ROOT));
                try (Dispatch folder = frame.folder()) {
                    visitFolder(frame, filter, state);
                } catch (IOException exception) {
                    checkInterrupted();
                    state.issues.add(new ScanIssue(frame.path(), "This phone folder could not be fully scanned."));
                }
            }
            // Confirm that the device path still exists before reporting a complete result.
            try (Dispatch verified = resolveFolder(windows, parts)) {
                checkInterrupted();
            } catch (IOException exception) {
                checkInterrupted();
                state.issues.add(new ScanIssue(location, "The phone folder became unavailable during the scan. Compare again."));
            }
            return new DirectorySnapshot(state.files, state.folderNames, state.excludedFiles, state.issues);
        }
    }

    private String[] pathParts(String location) throws IOException {
        String[] parts = Arrays.stream(location.split("\\\\")).filter(part -> !part.isEmpty()).toArray(String[]::new);
        if (parts.length < 3) {
            throw new IOException("A device name and storage folder are required.");
        }
        return parts;
    }

    private Dispatch resolveFolder(WindowsAutomation windows, String[] parts) throws IOException {
        Dispatch current = windows.computer();
        if (current == null) {
            throw new IOException("Windows This PC is unavailable.");
        }
        try {
            for (int index = 1; index < parts.length; index++) {
                Dispatch child = findFolder(current, parts[index], index == 1);
                current.close();
                current = child;
            }
            Dispatch result = current;
            current = null;
            return result;
        } finally {
            if (current != null) {
                current.close();
            }
        }
    }

    private Dispatch findFolder(Dispatch parent, String name, boolean deviceRoot) throws IOException {
        for (int attempt = 0; attempt < PATH_RESOLUTION_ATTEMPTS; attempt++) {
            checkInterrupted();
            try (Dispatch items = parent.callObject("Items")) {
                if (items != null) {
                    int count = items.intProperty("Count");
                    for (int index = 0; index < count; index++) {
                        try (Dispatch entry = items.callObject("Item", index)) {
                            if (entry != null && name.equalsIgnoreCase(entry.stringProperty("Name"))
                                    && entry.booleanProperty("IsFolder")) {
                                if (deviceRoot && entry.booleanProperty("IsFileSystem")) {
                                    throw new IOException("Use an absolute drive path for filesystem locations.");
                                }
                                Dispatch folder = entry.objectProperty("GetFolder");
                                if (folder != null) {
                                    return folder;
                                }
                            }
                        }
                    }
                }
            }
            if (attempt + 1 < PATH_RESOLUTION_ATTEMPTS) {
                pauseForDevice();
            }
        }
        throw new IOException("The selected phone folder is unavailable.");
    }

    private void visitFolder(FolderFrame frame, FolderFilter filter, ScanState state) throws IOException {
        try (Dispatch items = frame.folder().callObject("Items")) {
            if (items == null) {
                throw new IOException("The phone did not return directory entries.");
            }
            int count = items.intProperty("Count");
            for (int index = 0; index < count; index++) {
                checkInterrupted();
                try (Dispatch entry = items.callObject("Item", index)) {
                    if (entry == null) {
                        state.issues.add(new ScanIssue(frame.path(), "A phone entry became unavailable."));
                    } else {
                        visitEntry(entry, frame, filter, state);
                    }
                } catch (IOException exception) {
                    checkInterrupted();
                    state.issues.add(new ScanIssue(frame.path(), "A phone entry could not be read. Keep the device unlocked and connected."));
                }
            }
        }
    }

    private void visitEntry(Dispatch entry, FolderFrame frame, FolderFilter filter, ScanState state) throws IOException {
        String name = entry.stringProperty("Name");
        String path = frame.path() + "\\" + name;
        if (entry.booleanProperty("IsFolder")) {
            Dispatch child = entry.objectProperty("GetFolder");
            if (child == null) {
                state.issues.add(new ScanIssue(path, "This phone folder could not be opened."));
            } else {
                // Unmatched directories can still contain matching subdirectories.
                state.pending.add(new FolderFrame(child, name, path));
            }
        } else if (filter.includes(frame.name().toLowerCase(Locale.ROOT))) {
            readFile(entry, frame, state);
        } else {
            state.excludedFiles++;
        }
    }

    private void readFile(Dispatch entry, FolderFrame frame, ScanState state) throws IOException {
        String name = fileName(entry);
        String path = frame.path() + "\\" + name;
        // FolderItem.Size can incorrectly return zero for MTP. Only exact System.Size is accepted.
        Object rawSize = entry.call("ExtendedProperty", "System.Size");
        try {
            long size = rawSize == null ? -1 : Long.parseLong(rawSize.toString());
            if (size < 0) {
                throw new NumberFormatException("Missing or unsupported size.");
            }
            state.files.add(new FileMetadata(name, size, frame.name(), path));
        } catch (NumberFormatException exception) {
            state.issues.add(new ScanIssue(path, "The phone did not provide an exact file size. This file was not compared."));
        }
    }

    private String fileName(Dispatch entry) throws IOException {
        try {
            Object name = entry.call("ExtendedProperty", "System.FileName");
            if (name instanceof String text && !text.isBlank()) {
                return text;
            }
        } catch (IOException exception) {
            // Some devices provide the complete name only through FolderItem.Name.
        }
        return entry.stringProperty("Name");
    }

    private void pauseForDevice() throws IOException {
        try {
            Thread.sleep(250);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("The phone scan was interrupted.", exception);
        }
    }

    private void checkInterrupted() throws IOException {
        if (Thread.currentThread().isInterrupted()) {
            throw new IOException("The phone scan was interrupted.");
        }
    }

    private record FolderFrame(Dispatch folder, String name, String path) {
    }

    private static final class ScanState {
        private final ArrayList<FileMetadata> files = new ArrayList<>();
        private final HashSet<String> folderNames = new HashSet<>();
        private final ArrayList<ScanIssue> issues = new ArrayList<>();
        private final ArrayDeque<FolderFrame> pending = new ArrayDeque<>();
        private long excludedFiles;
    }
}
