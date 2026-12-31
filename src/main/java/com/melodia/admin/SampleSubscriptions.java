package com.melodia.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.melodia.admin.dto.PaymentStatus;
import com.melodia.admin.dto.PlanName;
import com.melodia.admin.dto.PlanStatusCount;
import com.melodia.admin.dto.SubscriptionFilter;
import com.melodia.admin.dto.SubscriptionStatus;
import com.melodia.admin.dto.SubscriptionView;

/**
 * Made-up monthly subscriptions kept in memory until the billing module is ready: one for each paying sample user. They
 * follow the sample payments, so the pages agree when the app starts. A restart brings them all back.
 */
@Component
public class SampleSubscriptions implements SubscriptionRecords, SubscriptionActions {

    private static final PlanName PREMIUM = new PlanName(1, "Premium");
    private static final PlanName FAMILY = new PlanName(2, "Family");

    private final Map<Long, SubscriptionView> subscriptions = new ConcurrentHashMap<>();

    public SampleSubscriptions(Clock clock) {
        Instant now = clock.instant();
        for (int id = 1; id <= SampleUserDirectory.SUBSCRIBERS; id++) {
            // The first 20 users have paid twice, because there are 60 payments for 40 users.
            int secondPayment = id + SampleUserDirectory.SUBSCRIBERS;
            int lastPayment = secondPayment <= SamplePayments.COUNT ? secondPayment : id;
            PaymentStatus paid = SamplePayments.sampleStatus(lastPayment);
            Instant paidAt = SamplePayments.sampleDate(lastPayment, now);
            Instant renewsAt = switch (paid) {
                case PENDING -> null;
                case FAILED -> paidAt;
                case SUCCEEDED, REFUNDED -> paidAt.plus(30, ChronoUnit.DAYS);
            };
            PlanName plan = SamplePayments.isFamily(id) ? FAMILY : PREMIUM;
            subscriptions.put((long) id, new SubscriptionView(id, id, SampleUserDirectory.emailOf(id), plan.id(),
                    plan.name(), sampleStatus(paid, renewsAt, now), SamplePayments.sampleDate(id, now), renewsAt));
        }
    }

    @Override
    public Page<SubscriptionView> find(SubscriptionFilter filter, Pageable pageable) {
        List<SubscriptionView> matches = subscriptions.values().stream()
                .filter(subscription -> filter.search() == null || subscription.userEmail().toLowerCase(Locale.ROOT)
                        .contains(filter.search().toLowerCase(Locale.ROOT)))
                .filter(subscription -> filter.status() == null || subscription.status() == filter.status())
                .filter(subscription -> filter.planId() == null || subscription.planId() == filter.planId())
                .sorted(comparator(pageable.getSort()))
                .toList();
        List<SubscriptionView> page = matches.stream()
                .skip(pageable.getOffset()).limit(pageable.getPageSize()).toList();
        return new PageImpl<>(page, pageable, matches.size());
    }

    @Override
    public Optional<SubscriptionView> findById(long id) {
        return Optional.ofNullable(subscriptions.get(id));
    }

    @Override
    public List<PlanName> findPlans() {
        return List.of(PREMIUM, FAMILY);
    }

    @Override
    public List<PlanStatusCount> countByPlanAndStatus() {
        return findPlans().stream()
                .flatMap(plan -> subscriptions.values().stream()
                        .filter(subscription -> subscription.planId() == plan.id())
                        .collect(Collectors.groupingBy(SubscriptionView::status, Collectors.counting()))
                        .entrySet().stream()
                        .map(group -> new PlanStatusCount(plan.id(), group.getKey(), group.getValue())))
                .toList();
    }

    /** The map runs this one at a time for each subscription, so only one of two requests can win. */
    @Override
    public boolean cancel(long subscriptionId) {
        AtomicBoolean cancelled = new AtomicBoolean();
        subscriptions.computeIfPresent(subscriptionId, (key, old) -> {
            if (old.status() != SubscriptionStatus.ACTIVE && old.status() != SubscriptionStatus.PAST_DUE) {
                return old;
            }
            cancelled.set(true);
            return new SubscriptionView(old.id(), old.userId(), old.userEmail(), old.planId(), old.planName(),
                    SubscriptionStatus.CANCELLED, old.startedAt(), old.renewsAt());
        });
        return cancelled.get();
    }

    private static SubscriptionStatus sampleStatus(PaymentStatus lastPayment, Instant renewsAt, Instant now) {
        return switch (lastPayment) {
            case PENDING -> SubscriptionStatus.PENDING;
            case FAILED -> SubscriptionStatus.PAST_DUE;
            case SUCCEEDED -> renewsAt.isAfter(now) ? SubscriptionStatus.ACTIVE : SubscriptionStatus.EXPIRED;
            case REFUNDED -> renewsAt.isAfter(now) ? SubscriptionStatus.CANCELLED : SubscriptionStatus.EXPIRED;
        };
    }

    private static Comparator<SubscriptionView> comparator(Sort sort) {
        Comparator<SubscriptionView> result = (a, b) -> 0;
        for (Sort.Order order : sort) {
            Comparator<SubscriptionView> next = switch (order.getProperty()) {
                case "id" -> Comparator.comparing(SubscriptionView::id);
                case "startedAt" -> Comparator.comparing(SubscriptionView::startedAt);
                case "renewsAt" -> Comparator.comparing(SubscriptionView::renewsAt,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                case "userEmail" -> Comparator.comparing(SubscriptionView::userEmail);
                default -> throw new IllegalArgumentException("Cannot sort by " + order.getProperty());
            };
            result = result.thenComparing(order.isAscending() ? next : next.reversed());
        }
        return result;
    }
}
