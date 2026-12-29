package com.home.media.difference.service.phone;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public record PhoneLocation(String path, List<String> parts) {

    public PhoneLocation {
        parts = List.copyOf(parts);
    }

    public static boolean matches(String location) {
        return location.regionMatches(true, 0, "This PC\\", 0, "This PC\\".length())
                || location.regionMatches(true, 0, "Ez a g\u00e9p\\", 0, "Ez a g\u00e9p\\".length());
    }

    public static PhoneLocation parse(String location) throws IOException {
        var parts = Arrays.stream(location.split("\\\\")).filter(part -> !part.isEmpty()).toList();
        if (parts.size() < 3) {
            throw new IOException("A device name and storage folder are required.");
        }
        return new PhoneLocation(location, parts);
    }

    public String folderName() {
        return parts.getLast();
    }
}
