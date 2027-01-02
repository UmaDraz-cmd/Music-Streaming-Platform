package com.melodia.account;

/**
 * Subscription lifecycle states matching the admin contract. CANCELLED stops renewal while access remains until
 * {@code renewsAt}, after which the subscription transitions to EXPIRED.
 */
public enum SubscriptionStatus {
    PENDING,
    ACTIVE,
    PAST_DUE,
    CANCELLED,
    EXPIRED
}
