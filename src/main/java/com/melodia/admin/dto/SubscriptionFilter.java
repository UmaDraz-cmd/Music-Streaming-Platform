package com.melodia.admin.dto;

/** Filters for the subscription list. A null field means "do not filter by this". */
public record SubscriptionFilter(String search, SubscriptionStatus status, Long planId) {
}
