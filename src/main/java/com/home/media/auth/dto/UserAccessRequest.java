package com.home.media.auth.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UserAccessRequest(@NotNull @Positive Long userId) {
}
