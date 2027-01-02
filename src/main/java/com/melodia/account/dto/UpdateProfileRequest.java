package com.melodia.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request payload for updating the signed-in user's own profile. */
public record UpdateProfileRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 120, message = "Display name must be 120 characters or less")
        String displayName) {
}
