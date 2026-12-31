package com.melodia.admin;

import java.time.Instant;

public interface DashboardStats {

    long countUsers();

    long sumRevenueCentsSince(Instant start);

    long countActiveSubscribers();

    long countTracks();

    long countSignupsSince(Instant start);
}