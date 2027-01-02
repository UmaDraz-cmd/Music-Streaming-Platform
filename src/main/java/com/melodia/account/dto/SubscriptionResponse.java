package com.melodia.account.dto;

import java.time.Instant;

import com.melodia.account.Subscription;
import com.melodia.account.SubscriptionStatus;

/** A user's subscription record. {@code renewsAt} is null while the first payment is pending. */
public record SubscriptionResponse(
        long id,
        long planId,
        String planName,
        SubscriptionStatus status,
        Instant startedAt,
        Instant renewsAt) {

    public static SubscriptionResponse from(Subscription subscription) {
        return new SubscriptionResponse(subscription.getId(), subscription.getPlan().getId(),
                subscription.getPlan().getName(), subscription.getStatus(), subscription.getStartedAt(),
                subscription.getRenewsAt());
    }
}
