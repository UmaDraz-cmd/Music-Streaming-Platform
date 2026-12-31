package com.melodia.admin.dto;

/**
 * The names from the module guide. CANCELLED means it will not renew, but the user keeps it until the renewal date.
 * After that date it is EXPIRED.
 */
public enum SubscriptionStatus {
    PENDING, ACTIVE, PAST_DUE, CANCELLED, EXPIRED
}
