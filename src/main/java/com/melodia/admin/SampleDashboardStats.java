package com.melodia.admin;

import java.time.Instant;

import org.springframework.stereotype.Component;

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

}