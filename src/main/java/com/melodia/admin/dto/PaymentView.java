package com.melodia.admin.dto;

import java.time.Instant;

/** What an admin may see about a payment. refundedAt is null unless the payment was refunded. */
public record PaymentView(
        long id,
        long userId,
        String userEmail,
        long subscriptionId,
        long amountCents,
        PaymentStatus status,
        String providerRef,
        Instant createdAt,
        Instant refundedAt) {
}
