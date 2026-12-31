package com.melodia.admin.dto;

import java.time.Instant;

/** What an admin may see about a subscription. renewsAt is null while the first payment is pending. */
public record SubscriptionView(
        long id,
        long userId,
        String userEmail,
        long planId,
        String planName,
        SubscriptionStatus status,
        Instant startedAt,
        Instant renewsAt) {
}
