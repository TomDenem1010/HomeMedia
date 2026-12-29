package com.home.media.difference.service;

import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;
import com.home.media.difference.service.phone.PhoneDirectoryReader;
import com.home.media.difference.service.phone.PhoneLocation;
import com.home.media.difference.service.phone.PhoneScanExecutor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.lang.foreign.ValueLayout;

@Component
@RequiredArgsConstructor
public class PortableDeviceScanner implements LocationScanner {

    private final PhoneScanExecutor executor;
    private final PhoneDirectoryReader directoryReader;

    @Override
    public boolean supports(String location) {
        return PhoneLocation.matches(location);
    }

    @Override
    public String accessFailureMessage() {
        return "Cannot scan this phone location. Unlock the phone, enable File transfer (MTP), keep it connected, and check the folder path.";
    }

    @Override
    public DirectorySnapshot scan(String location, FolderFilter filter) throws IOException {
        requireSupportedPlatform();
        return executor.execute(() -> directoryReader.scan(location, filter));
    }

    private void requireSupportedPlatform() throws IOException {
        if (!System.getProperty("os.name").startsWith("Windows") || ValueLayout.ADDRESS.byteSize() != 8) {
            throw new IOException("Phone scanning requires 64-bit Windows.");
        }
    }
}
