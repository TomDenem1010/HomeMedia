package com.home.media.auth.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UserLookup(@NotNull @Positive Long id) {
}
