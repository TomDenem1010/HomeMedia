package com.home.media.difference.model;

import java.util.Set;

public record FolderFilter(boolean enabled, Set<String> names) {

    public FolderFilter {
        names = Set.copyOf(names);
    }

    public static FolderFilter all() {
        return new FolderFilter(false, Set.of());
    }

    public static FolderFilter matching(Set<String> names) {
        return new FolderFilter(true, names);
    }

    public boolean includes(String normalizedName) {
        return !enabled || names.contains(normalizedName);
    }
}
