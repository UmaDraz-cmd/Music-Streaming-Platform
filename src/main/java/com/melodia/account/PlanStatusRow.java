package com.melodia.account;

/** Database projection for grouped subscription counts by plan and status. */
public record PlanStatusRow(Long planId, SubscriptionStatus status, Long count) {
}
