package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import com.melodia.admin.dto.DailyPlays;
import com.melodia.admin.dto.DashboardSummary;
import com.melodia.admin.dto.SubscriptionFilter;
import com.melodia.admin.dto.SubscriptionStatus;
import com.melodia.admin.dto.TopTrack;
import com.melodia.admin.dto.UserFilter;

/** The same number must not be different on two admin pages. */
class PagesAgreeTests {

    private static final PageRequest EVERYTHING = PageRequest.of(0, 100);

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-20T10:00:00Z"), ZoneId.of("Asia/Karachi"));
    private final SampleUserDirectory users = new SampleUserDirectory(clock);
    private final SamplePayments payments = new SamplePayments(clock);
    private final SampleSubscriptions subscriptions = new SampleSubscriptions(clock);
    private final DashboardService dashboard = new DashboardService(
            new SampleDashboardStats(users, payments, subscriptions), clock);

    @Test
    void dashboardMatchesTheUserPaymentAndSubscriptionPages() {
        DashboardSummary summary = dashboard.getSummary();

        assertThat(summary.totalUsers())
                .isEqualTo(users.find(new UserFilter(null, null, null), EVERYTHING).getTotalElements());
        assertThat(summary.recentSignups()).isEqualTo(6);
        assertThat(summary.activeSubscribers()).isEqualTo(subscriptions
                .find(new SubscriptionFilter(null, SubscriptionStatus.ACTIVE, null), EVERYTHING).getTotalElements());
        assertThat(summary.monthlyRevenueCents()).isPositive()
                .isEqualTo(new PaymentReportService(payments, payments, null, clock).getRevenue(1).get(0).netCents());
    }

    @Test
    void deletingAUserLowersTheDashboardTotal() {
        long before = dashboard.getSummary().totalUsers();
        users.delete(10);
        assertThat(dashboard.getSummary().totalUsers()).isEqualTo(before - 1);
    }

    @Test
    void nobodySubscribesBeforeJoining() {
        subscriptions.find(new SubscriptionFilter(null, null, null), EVERYTHING)
                .forEach(subscription -> assertThat(subscription.startedAt())
                        .isAfter(users.findById(subscription.userId()).orElseThrow().createdAt()));
    }

    @Test
    void topTracksNeverHaveMorePlaysThanTheChart() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 7);
        long chart = dashboard.getPlaysPerDay(from, to).stream().mapToLong(DailyPlays::plays).sum();
        long tracks = dashboard.getTopTracks(from, to, 50).stream().mapToLong(TopTrack::plays).sum();
        assertThat(tracks).isPositive().isLessThanOrEqualTo(chart);
    }
}
