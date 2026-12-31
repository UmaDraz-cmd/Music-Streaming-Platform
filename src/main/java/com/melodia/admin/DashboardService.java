package com.melodia.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

import com.melodia.admin.dto.DashboardSummary;
@Service
public class DashboardService {

    private static final ZoneId PAKISTAN = ZoneId.of("Asia/Karachi");

    private final DashboardStats stats;

    public DashboardService(DashboardStats stats) {
        this.stats = stats;
    }

    public DashboardSummary getSummary() {
        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        Instant monthStart = LocalDate.now(PAKISTAN)
                .withDayOfMonth(1).atStartOfDay(PAKISTAN).toInstant();

        return new DashboardSummary(
                stats.countUsers(),
                stats.countActiveSubscribers(),
                stats.sumRevenueCentsSince(monthStart),
                stats.countTracks(),
                stats.countSignupsSince(sevenDaysAgo));    }
}