package com.home.media.auth.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Authority {
    AUTH("Manage users and their permissions."),
    DIFFERENCE("Compare files across backup locations."),
    VIDEO("Import, search and play videos.");

    private final String description;
}
