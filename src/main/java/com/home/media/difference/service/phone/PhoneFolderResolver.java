package com.home.media.difference.service.phone;

import com.home.media.difference.exception.LocationScanException;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import com.home.media.difference.windows.WindowsAutomation;
import org.springframework.stereotype.Component;

@Component
public class PhoneFolderResolver {

    private static final int RESOLUTION_ATTEMPTS = 4;

    public Dispatch resolve(WindowsAutomation windows, PhoneLocation location) {
        Dispatch current = windows.computer();
        if (current == null) {
            throw new LocationScanException("Windows This PC is unavailable.");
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

    private Dispatch findFolder(Dispatch parent, String name, boolean deviceRoot) {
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
        throw new LocationScanException("The selected phone folder is unavailable.");
    }

    private Dispatch findChild(Dispatch parent, String name, boolean deviceRoot) {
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

    private Dispatch matchingFolder(Dispatch entry, String name, boolean deviceRoot) {
        if (entry == null || !name.equalsIgnoreCase(entry.stringProperty("Name")) || !entry.booleanProperty("IsFolder")) {
            return null;
        }
        if (deviceRoot && entry.booleanProperty("IsFileSystem")) {
            throw new LocationScanException("Use an absolute drive path for filesystem locations.");
        }
        return entry.objectProperty("GetFolder");
    }

    private void pauseForDevice() {
        try {
            Thread.sleep(250);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LocationScanException("The phone scan was interrupted.", exception);
        }
    }

    private void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) {
            throw new LocationScanException("The phone scan was interrupted.");
        }
    }
}
