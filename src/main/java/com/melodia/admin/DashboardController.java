package com.melodia.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.melodia.admin.dto.DashboardSummary;

@RestController
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin/api/stats/summary")
    public DashboardSummary getSummary() {
        return dashboardService.getSummary();
    }
}
