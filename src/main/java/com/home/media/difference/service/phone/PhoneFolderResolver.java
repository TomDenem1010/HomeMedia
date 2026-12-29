package com.home.media.difference.service.phone;

import com.home.media.difference.windows.WindowsAutomation;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class PhoneFolderResolver {

    private static final int RESOLUTION_ATTEMPTS = 4;

    public Dispatch resolve(WindowsAutomation windows, PhoneLocation location) throws IOException {
        Dispatch current = windows.computer();
        if (current == null) {
            throw new IOException("Windows This PC is unavailable.");
        }
        try {
            for (int index = 1; index < location.parts().size(); index++) {
                Dispatch child = findFolder(current, location.parts().get(index), index == 1);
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
        for (int attempt = 0; attempt < RESOLUTION_ATTEMPTS; attempt++) {
            checkInterrupted();
            Dispatch folder = findChild(parent, name, deviceRoot);
            if (folder != null) {
                return folder;
            }
            if (attempt + 1 < RESOLUTION_ATTEMPTS) {
                pauseForDevice();
            }
        }
        throw new IOException("The selected phone folder is unavailable.");
    }

    private Dispatch findChild(Dispatch parent, String name, boolean deviceRoot) throws IOException {
        try (Dispatch items = parent.callObject("Items")) {
            int count = items == null ? 0 : items.intProperty("Count");
            for (int index = 0; index < count; index++) {
                try (Dispatch entry = items.callObject("Item", index)) {
                    Dispatch folder = matchingFolder(entry, name, deviceRoot);
                    if (folder != null) {
                        return folder;
                    }
                }
            }
        }
        return null;
    }

    private Dispatch matchingFolder(Dispatch entry, String name, boolean deviceRoot) throws IOException {
        if (entry == null || !name.equalsIgnoreCase(entry.stringProperty("Name")) || !entry.booleanProperty("IsFolder")) {
            return null;
        }
        if (deviceRoot && entry.booleanProperty("IsFileSystem")) {
            throw new IOException("Use an absolute drive path for filesystem locations.");
        }
        return entry.objectProperty("GetFolder");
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
}
