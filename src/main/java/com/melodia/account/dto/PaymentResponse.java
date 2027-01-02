package com.melodia.account.dto;

import java.time.Instant;

import com.melodia.account.Payment;
import com.melodia.account.PaymentStatus;

/** A payment record priced in whole cents. {@code refundedAt} is null unless the payment was refunded. */
public record PaymentResponse(
        long id,
        long subscriptionId,
        long amountCents,
        PaymentStatus status,
        String providerRef,
        Instant createdAt,
        Instant refundedAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getSubscription().getId(), payment.getAmountCents(),
                payment.getStatus(), payment.getProviderRef(), payment.getCreatedAt(), payment.getRefundedAt());
    }
}
