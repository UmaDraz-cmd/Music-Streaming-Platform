package com.melodia.admin.dto;

/** How many subscriptions one plan has in one status. */
public record PlanStatusCount(long planId, SubscriptionStatus status, long count) {
}
