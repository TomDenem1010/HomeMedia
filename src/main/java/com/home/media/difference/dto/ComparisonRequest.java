package com.home.media.difference.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComparisonRequest(
        @NotBlank(message = "Enter the first folder path.")
        @Size(max = 32767, message = "The first path is too long.") String firstPath,
        @NotBlank(message = "Enter the second folder path.")
        @Size(max = 32767, message = "The second path is too long.") String secondPath) {
}
