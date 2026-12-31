package com.melodia.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.melodia.admin.dto.DailyPlays;
import com.melodia.admin.dto.DashboardSummary;
import com.melodia.admin.dto.TopTrack;

@Service
public class DashboardService {

    private final DashboardStats stats;
    private final Clock clock;

    public DashboardService(DashboardStats stats, Clock clock) {
        this.stats = stats;
        this.clock = clock;
    }

    public DashboardSummary getSummary() {
        Instant sevenDaysAgo = clock.instant().minus(7, ChronoUnit.DAYS);
        Instant monthStart = LocalDate.now(clock)
                .withDayOfMonth(1).atStartOfDay(clock.getZone()).toInstant();

        return new DashboardSummary(
                stats.countUsers(),
                stats.countActiveSubscribers(),
                stats.sumRevenueCentsSince(monthStart),
                stats.countTracks(),
                stats.countSignupsSince(sevenDaysAgo));
    }

    public List<DailyPlays> getPlaysPerDay(LocalDate from, LocalDate to) {
        Map<LocalDate, Long> playsByDay = stats.countPlaysPerDay(from, to).stream()
                .collect(Collectors.toMap(DailyPlays::day, DailyPlays::plays));

        return from.datesUntil(to.plusDays(1))
                .map(day -> new DailyPlays(day, playsByDay.getOrDefault(day, 0L)))
                .toList();
    }

    public List<TopTrack> getTopTracks(LocalDate from, LocalDate to, int limit) {
        return stats.findTopTracks(from, to, limit);
    }
}
