package com.home.media.difference.service.phone;

import com.home.media.difference.dto.FileMetadata;
import com.home.media.difference.service.SnapshotCollector;
import com.home.media.difference.windows.WindowsAutomation.Dispatch;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.OptionalLong;

@Component
public class PhoneFileReader {

    public void read(Dispatch entry, PhoneFolder folder, SnapshotCollector snapshot) throws IOException {
        String name = fileName(entry);
        String path = folder.childPath(name);
        OptionalLong size = exactSize(entry);
        if (size.isEmpty()) {
            snapshot.addIssue(path, "The phone did not provide an exact file size. This file was not compared.");
            return;
        }
        snapshot.addFile(new FileMetadata(name, size.getAsLong(), folder.name(), path));
    }

    private OptionalLong exactSize(Dispatch entry) throws IOException {
        Object rawSize = entry.call("ExtendedProperty", "System.Size");
        if (rawSize == null) {
            return OptionalLong.empty();
        }
        try {
            long size = Long.parseLong(rawSize.toString());
            return size < 0 ? OptionalLong.empty() : OptionalLong.of(size);
        } catch (NumberFormatException exception) {
            return OptionalLong.empty();
        }
    }

    private String fileName(Dispatch entry) throws IOException {
        try {
            Object name = entry.call("ExtendedProperty", "System.FileName");
            if (name instanceof String text && !text.isBlank()) {
                return text;
            }
        } catch (IOException exception) {
        }
        return entry.stringProperty("Name");
    }
}
