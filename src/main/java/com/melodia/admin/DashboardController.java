package com.melodia.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.DailyPlays;
import com.melodia.admin.dto.DashboardSummary;
import com.melodia.admin.dto.TopTrack;

@RestController
public class DashboardController {

    private static final int MAX_TOP_TRACKS = 50;

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin/api/stats/summary")
    public DashboardSummary getSummary() {
        return dashboardService.getSummary();
    }

    @GetMapping("/admin/api/stats/plays")
    public List<DailyPlays> getPlaysPerDay(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        checkPeriod(from, to);
        return dashboardService.getPlaysPerDay(from, to);
    }

    @GetMapping("/admin/api/stats/top-tracks")
    public List<TopTrack> getTopTracks(@RequestParam LocalDate from, @RequestParam LocalDate to,
            @RequestParam(defaultValue = "10") int limit) {
        checkPeriod(from, to);
        if (limit < 1 || limit > MAX_TOP_TRACKS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose between 1 and 50 tracks");
        }
        return dashboardService.getTopTracks(from, to, limit);
    }

    private static void checkPeriod(LocalDate from, LocalDate to) {
        ListRequests.checkDates(from, to);
        if (to.isAfter(from.plusYears(1))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose one year or less");
        }
    }
}
