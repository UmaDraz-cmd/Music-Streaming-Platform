package com.melodia.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.LongStream;

import org.springframework.stereotype.Component;

import com.melodia.admin.dto.DailyPlays;
import com.melodia.admin.dto.PlanStatusCount;
import com.melodia.admin.dto.SubscriptionStatus;
import com.melodia.admin.dto.TopTrack;

/**
 * Dashboard numbers until the real tables are ready. Users, revenue and subscribers are counted from the same sample
 * data as the other admin pages, so the pages agree. Tracks and plays are made up here.
 */
@Component
public class SampleDashboardStats implements DashboardStats {

    private static final int TRACKS = 100;

    private final UserDirectory users;
    private final PaymentRecords payments;
    private final SubscriptionRecords subscriptions;

    public SampleDashboardStats(UserDirectory users, PaymentRecords payments, SubscriptionRecords subscriptions) {
        this.users = users;
        this.payments = payments;
        this.subscriptions = subscriptions;
    }

    @Override
    public long countUsers() {
        return users.count();
    }

    @Override
    public long sumRevenueCentsSince(Instant start) {
        return payments.sumReceivedCents(start, Instant.MAX) - payments.sumRefundedCents(start, Instant.MAX);
    }

    @Override
    public long countActiveSubscribers() {
        return subscriptions.countByPlanAndStatus().stream()
                .filter(group -> group.status() == SubscriptionStatus.ACTIVE)
                .mapToLong(PlanStatusCount::count)
                .sum();
    }

    @Override
    public long countTracks() {
        return TRACKS;
    }

    @Override
    public long countSignupsSince(Instant start) {
        return users.countCreatedSince(start);
    }

    @Override
    public List<DailyPlays> countPlaysPerDay(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1))
                .map(day -> new DailyPlays(day, 200 + day.getDayOfYear() * 37 % 150))
                .toList();
    }

    /** Shares out the plays of the same days: track 1 gets the most and track 100 the least. */
    @Override
    public List<TopTrack> findTopTracks(LocalDate from, LocalDate to, int limit) {
        long allPlays = countPlaysPerDay(from, to).stream().mapToLong(DailyPlays::plays).sum();
        long allShares = TRACKS * (TRACKS + 1) / 2;
        return LongStream.rangeClosed(1, Math.min(limit, TRACKS))
                .mapToObj(id -> new TopTrack(id, "Sample track " + id, "Sample artist " + (id % 10 + 1),
                        allPlays * (TRACKS + 1 - id) / allShares))
                .toList();
    }
}
