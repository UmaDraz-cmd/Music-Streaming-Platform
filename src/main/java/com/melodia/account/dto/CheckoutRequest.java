package com.melodia.account.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Request payload to start checkout for a paid plan. */
public record CheckoutRequest(
        @NotNull(message = "Plan ID is required")
        @Positive(message = "Plan ID must be positive")
        Long planId) {
}
