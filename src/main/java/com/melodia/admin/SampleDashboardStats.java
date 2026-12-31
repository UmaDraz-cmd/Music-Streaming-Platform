package com.melodia.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.melodia.admin.dto.DailyPlays;
import com.melodia.admin.dto.PlanStatusCount;
import com.melodia.admin.dto.SubscriptionStatus;

@Component
public class SampleDashboardStats implements DashboardStats {

    private final PaymentRecords payments;
    private final SubscriptionRecords subscriptions;

    public SampleDashboardStats(PaymentRecords payments, SubscriptionRecords subscriptions) {
        this.payments = payments;
        this.subscriptions = subscriptions;
    }

    @Override
    public long countUsers() {
        return 1250;
    }

    @Override
    public long sumRevenueCentsSince(Instant start) {
        return payments.sumReceivedCents(start, Instant.MAX) - payments.sumRefundedCents(start, Instant.MAX);
    }
    @Override
     public long countActiveSubscribers(){
        return subscriptions.countByPlanAndStatus().stream()
                .filter(group -> group.status() == SubscriptionStatus.ACTIVE)
                .mapToLong(PlanStatusCount::count)
                .sum();
    }
    
    @Override
    public long countTracks()
    {
        return 100;
    }
    @Override
    public long countSignupsSince(Instant start)
    {
        return 77;
    }

    @Override
    public List<DailyPlays> countPlaysPerDay(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1))
                .map(day -> new DailyPlays(day, 200 + day.getDayOfYear() * 37 % 150))
                .toList();
    }
}
