package com.melodia.account;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Reads available paid plans in display order. */
@Service
public class PlanService {

    private final PlanRepository plans;

    public PlanService(PlanRepository plans) {
        this.plans = plans;
    }

    @Transactional(readOnly = true)
    public List<Plan> findAllPlans() {
        return plans.findAllByOrderByDisplayOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Plan> findActivePlans() {
        return plans.findAllByActiveTrueOrderByDisplayOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public Plan getActivePlan(long planId) {
        Plan plan = plans.findById(planId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
        if (!plan.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This plan is no longer available");
        }
        return plan;
    }
}
