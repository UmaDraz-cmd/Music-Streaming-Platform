package com.melodia.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.melodia.admin.dto.DailyPlays;

@Component
public class SampleDashboardStats implements DashboardStats {

    @Override
    public long countUsers() {
        return 1250;
    }

    @Override
    public long sumRevenueCentsSince(Instant start) {
        return 499000;
    }
    @Override
     public long countActiveSubscribers(){
        return 100;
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
