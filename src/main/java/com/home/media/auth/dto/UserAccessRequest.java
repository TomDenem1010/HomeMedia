package com.home.media.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record UserAccessRequest(@NotBlank String username) {
}
