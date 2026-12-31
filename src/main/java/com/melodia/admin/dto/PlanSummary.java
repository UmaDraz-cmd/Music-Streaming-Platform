package com.melodia.admin.dto;

import java.util.Map;

/** One plan with its number of subscriptions in every status, including the ones with zero. */
public record PlanSummary(long planId, String planName, Map<SubscriptionStatus, Long> countByStatus) {
}
