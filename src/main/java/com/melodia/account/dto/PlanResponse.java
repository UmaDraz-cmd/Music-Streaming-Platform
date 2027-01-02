package com.melodia.account.dto;

import com.melodia.account.Plan;

/** A paid subscription plan priced in whole cents. */
public record PlanResponse(
        long id,
        String code,
        String name,
        long priceCents,
        int displayOrder) {

    public static PlanResponse from(Plan plan) {
        return new PlanResponse(plan.getId(), plan.getCode(), plan.getName(), plan.getPriceCents(),
                plan.getDisplayOrder());
    }
}
