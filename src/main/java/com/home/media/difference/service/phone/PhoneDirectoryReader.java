package com.home.media.difference.service.phone;

import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.SnapshotCollector;
import com.home.media.difference.windows.WindowsAutomation;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayDeque;

@Component
@RequiredArgsConstructor
public class PhoneDirectoryReader {

    private final PhoneFolderResolver folderResolver;
    private final PhoneFileReader fileReader;

    public DirectorySnapshot scan(String location, FolderFilter filter) throws IOException {
        PhoneLocation phone = PhoneLocation.parse(location);
        var snapshot = new SnapshotCollector(filter);
        try (var windows = new WindowsAutomation()) {
            Dispatch root = folderResolver.resolve(windows, phone);
            walk(new PhoneFolder(root, phone.folderName(), phone.path()), snapshot);
            verifyStillAvailable(windows, phone, snapshot);
            return snapshot.toSnapshot();
        }
    }

    private void walk(PhoneFolder root, SnapshotCollector snapshot) throws IOException {
        var state = new TraversalState(snapshot);
        state.pending.add(root);
        while (!state.pending.isEmpty()) {
            checkInterrupted();
            PhoneFolder folder = state.pending.removeLast();
            snapshot.addFolder(folder.name());
            scanFolder(folder, state);
        }
    }

    private void scanFolder(PhoneFolder folder, TraversalState state) throws IOException {
        try (Dispatch handle = folder.handle()) {
            visitFolder(handle, folder, state);
        } catch (IOException exception) {
            checkInterrupted();
            state.snapshot.addIssue(folder.path(), "This phone folder could not be fully scanned.");
        }
    }

    private void visitFolder(Dispatch handle, PhoneFolder folder, TraversalState state) throws IOException {
        try (Dispatch items = handle.callObject("Items")) {
            if (items == null) {
                throw new IOException("The phone did not return directory entries.");
            }
            int count = items.intProperty("Count");
            for (int index = 0; index < count; index++) {
                checkInterrupted();
                readEntry(items, index, folder, state);
            }
        }
    }

    private void readEntry(Dispatch items, int index, PhoneFolder folder, TraversalState state) throws IOException {
        try (Dispatch entry = items.callObject("Item", index)) {
            if (entry == null) {
                state.snapshot.addIssue(folder.path(), "A phone entry became unavailable.");
            } else {
                visitEntry(entry, folder, state);
            }
        } catch (IOException exception) {
            checkInterrupted();
            state.snapshot.addIssue(folder.path(), "A phone entry could not be read. Keep the device unlocked and connected.");
        }
    }

    private void visitEntry(Dispatch entry, PhoneFolder folder, TraversalState state) throws IOException {
        String name = entry.stringProperty("Name");
        if (entry.booleanProperty("IsFolder")) {
            enqueueFolder(entry, folder, name, state);
        } else if (state.snapshot.includesFolder(folder.name())) {
            fileReader.read(entry, folder, state.snapshot);
        } else {
            state.snapshot.excludeFile();
        }
    }

    private void enqueueFolder(Dispatch entry, PhoneFolder parent, String name, TraversalState state) throws IOException {
        Dispatch child = entry.objectProperty("GetFolder");
        if (child == null) {
            state.snapshot.addIssue(parent.childPath(name), "This phone folder could not be opened.");
        } else {
            state.pending.add(new PhoneFolder(child, name, parent.childPath(name)));
        }
    }

    private void verifyStillAvailable(WindowsAutomation windows, PhoneLocation phone, SnapshotCollector snapshot) throws IOException {
        try {
            Dispatch verified = folderResolver.resolve(windows, phone);
            try {
                checkInterrupted();
            } finally {
                verified.close();
            }
        } catch (IOException exception) {
            checkInterrupted();
            snapshot.addIssue(phone.path(), "The phone folder became unavailable during the scan. Compare again.");
        }
    }

    private void checkInterrupted() throws IOException {
        if (Thread.currentThread().isInterrupted()) {
            throw new IOException("The phone scan was interrupted.");
        }
    }

    @RequiredArgsConstructor
    private static final class TraversalState {
        private final SnapshotCollector snapshot;
        private final ArrayDeque<PhoneFolder> pending = new ArrayDeque<>();
    }
}
