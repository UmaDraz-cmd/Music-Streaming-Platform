package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.melodia.admin.dto.DailyPlays;

class DashboardServiceTests {

    // 1 December 2026, 2 AM in Pakistan. In UTC it is still 30 November.
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T21:00:00Z"), ZoneId.of("Asia/Karachi"));
    private final DashboardStats stats = mock(DashboardStats.class);
    private final DashboardService service = new DashboardService(stats, clock);

    @Test
    void daysWithoutPlaysAreShownAsZero() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        LocalDate wednesday = monday.plusDays(2);
        when(stats.countPlaysPerDay(monday, wednesday))
                .thenReturn(List.of(new DailyPlays(monday, 5), new DailyPlays(wednesday, 8)));

        assertThat(service.getPlaysPerDay(monday, wednesday)).containsExactly(
                new DailyPlays(monday, 5),
                new DailyPlays(monday.plusDays(1), 0),
                new DailyPlays(wednesday, 8));
    }

    @Test
    void revenueCountsFromMidnightOnTheFirstInPakistan() {
        service.getSummary();

        verify(stats).sumRevenueCentsSince(Instant.parse("2026-11-30T19:00:00Z"));
    }

    @Test
    void recentSignupsCountTheLastSevenDays() {
        service.getSummary();

        verify(stats).countSignupsSince(Instant.parse("2026-11-23T21:00:00Z"));
    }
}
