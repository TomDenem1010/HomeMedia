package com.home.media.auth.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Authority {
    AUTH("Manage users and their permissions."),
    DIFFERENCE("Compare files across backup locations.");

    private final String description;
}
