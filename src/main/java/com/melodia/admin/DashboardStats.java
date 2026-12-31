package com.melodia.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.melodia.admin.dto.DailyPlays;
import com.melodia.admin.dto.TopTrack;

public interface DashboardStats {

    long countUsers();

    long sumRevenueCentsSince(Instant start);

    long countActiveSubscribers();

    long countTracks();

    long countSignupsSince(Instant start);

    /** Plays grouped by day in Pakistan time, both dates included. Days with no plays may be missing. */
    List<DailyPlays> countPlaysPerDay(LocalDate from, LocalDate to);

    /** The most-played tracks on these days in Pakistan time, both dates included, most plays first. */
    List<TopTrack> findTopTracks(LocalDate from, LocalDate to, int limit);
}
