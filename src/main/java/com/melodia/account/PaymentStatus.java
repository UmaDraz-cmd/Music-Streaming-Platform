package com.melodia.account;

/**
 * Payment lifecycle states matching the admin contract. A refunded payment transitions atomically from SUCCEEDED to
 * REFUNDED.
 */
public enum PaymentStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    REFUNDED
}
