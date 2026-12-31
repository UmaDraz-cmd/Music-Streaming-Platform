package com.melodia.admin;

import java.time.Clock;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.PlanName;
import com.melodia.admin.dto.PlanStatusCount;
import com.melodia.admin.dto.PlanSummary;
import com.melodia.admin.dto.SubscriptionFilter;
import com.melodia.admin.dto.SubscriptionStatus;
import com.melodia.admin.dto.SubscriptionView;

/** The rules for the subscription list, the numbers for each plan, and cancelling. */
@Service
public class SubscriptionReportService {

    private final SubscriptionRecords subscriptions;
    private final SubscriptionActions billing;
    private final AuditLogRepository auditLog;
    private final Clock clock;

    public SubscriptionReportService(SubscriptionRecords subscriptions, SubscriptionActions billing,
            AuditLogRepository auditLog, Clock clock) {
        this.subscriptions = subscriptions;
        this.billing = billing;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    public Page<SubscriptionView> findSubscriptions(SubscriptionFilter filter, Pageable pageable) {
        return subscriptions.find(filter, pageable);
    }

    /** One entry for each plan. The database counts, and the missing groups are added here as zero. */
    public List<PlanSummary> getPlanSummaries() {
        List<PlanStatusCount> counts = subscriptions.countByPlanAndStatus();
        return subscriptions.findPlans().stream()
                .map(plan -> summaryOf(plan, counts))
                .toList();
    }

    /**
     * The audit record is written first: if it fails, nothing is cancelled. If billing refuses, the exception undoes
     * the record too.
     */
    @Transactional
    public SubscriptionView cancel(long id, String admin) {
        SubscriptionView subscription = getSubscription(id);
        if (subscription.status() != SubscriptionStatus.ACTIVE
                && subscription.status() != SubscriptionStatus.PAST_DUE) {
            throw cannotBeCancelled();
        }
        auditLog.save(new AuditLog(admin, AuditAction.SUBSCRIPTION_CANCELLED, "SUBSCRIPTION", id,
                subscription.userEmail() + ": " + subscription.planName(), clock.instant()));
        if (!billing.cancel(id)) {
            throw cannotBeCancelled();
        }
        return getSubscription(id);
    }

    private static PlanSummary summaryOf(PlanName plan, List<PlanStatusCount> counts) {
        Map<SubscriptionStatus, Long> byStatus = new EnumMap<>(SubscriptionStatus.class);
        for (SubscriptionStatus status : SubscriptionStatus.values()) {
            byStatus.put(status, 0L);
        }
        for (PlanStatusCount count : counts) {
            if (count.planId() == plan.id()) {
                byStatus.put(count.status(), count.count());
            }
        }
        return new PlanSummary(plan.id(), plan.name(), byStatus);
    }

    private SubscriptionView getSubscription(long id) {
        return subscriptions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"));
    }

    private static ResponseStatusException cannotBeCancelled() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "Only an active or past due subscription can be cancelled");
    }
}
