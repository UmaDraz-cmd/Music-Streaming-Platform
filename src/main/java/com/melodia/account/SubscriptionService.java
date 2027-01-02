package com.melodia.account;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Manages paid subscriptions, grouped plan/status counts, expiry transitions, and atomic cancellation. */
@Service
public class SubscriptionService {

    static final int BILLING_PERIOD_DAYS = 30;

    private final SubscriptionRepository subscriptions;
    private final Clock clock;

    public SubscriptionService(SubscriptionRepository subscriptions, Clock clock) {
        this.subscriptions = subscriptions;
        this.clock = clock;
    }

    @Transactional
    public Subscription createPendingSubscription(User user, Plan plan) {
        return subscriptions.save(new Subscription(user, plan, SubscriptionStatus.PENDING, clock.instant(), null));
    }

    @Transactional
    public Subscription activate(long subscriptionId) {
        Subscription subscription = requireSubscription(subscriptionId);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setRenewsAt(clock.instant().plus(BILLING_PERIOD_DAYS, ChronoUnit.DAYS));
        return subscriptions.save(subscription);
    }

    @Transactional
    public Subscription markPastDue(long subscriptionId) {
        Subscription subscription = requireSubscription(subscriptionId);
        subscription.setStatus(SubscriptionStatus.PAST_DUE);
        if (subscription.getRenewsAt() == null) {
            subscription.setRenewsAt(clock.instant());
        }
        return subscriptions.save(subscription);
    }

    @Transactional(readOnly = true)
    public List<Subscription> findForUser(User user) {
        return subscriptions.findByUserIdOrderByStartedAtDescIdDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public Page<Subscription> find(String search, SubscriptionStatus status, Long planId, Pageable pageable) {
        return subscriptions.findAll(AccountSpecifications.subscriptionsMatching(search, status, planId), pageable);
    }

    @Transactional(readOnly = true)
    public Optional<Subscription> findById(long id) {
        return subscriptions.findWithUserAndPlanById(id);
    }

    @Transactional(readOnly = true)
    public List<PlanStatusRow> countByPlanAndStatus() {
        return subscriptions.countByPlanAndStatus();
    }

    /**
     * Atomically cancels an ACTIVE or PAST_DUE subscription so two concurrent clicks cannot both cancel it.
     *
     * @return false if the subscription does not exist or can no longer be cancelled
     */
    @Transactional
    public boolean cancel(long subscriptionId) {
        return subscriptions.cancelIfActiveOrPastDue(subscriptionId) == 1;
    }

    @Transactional
    public Subscription cancelForUser(long subscriptionId, String userEmail) {
        Subscription existing = requireSubscription(subscriptionId);
        String normalizedEmail = User.normalizeEmail(userEmail);
        if (!existing.getUser().getEmail().equals(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found");
        }
        if (subscriptions.cancelIfActiveOrPastDue(subscriptionId) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only an active or past due subscription can be cancelled");
        }
        return requireSubscription(subscriptionId);
    }

    @Transactional
    public int expireCancelledDue() {
        Instant now = clock.instant();
        return subscriptions.expireCancelledDue(now);
    }

    private Subscription requireSubscription(long id) {
        return subscriptions.findWithUserAndPlanById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"));
    }
}
