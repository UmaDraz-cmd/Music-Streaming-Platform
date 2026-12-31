package com.melodia.admin;

import java.security.Principal;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.melodia.admin.dto.PlanSummary;
import com.melodia.admin.dto.SubscriptionFilter;
import com.melodia.admin.dto.SubscriptionStatus;
import com.melodia.admin.dto.SubscriptionView;
import com.melodia.common.dto.PageResponse;

@RestController
@RequestMapping("/admin/api/subscriptions")
public class SubscriptionReportController {

    private static final List<String> SORT_FIELDS = List.of("startedAt", "renewsAt", "userEmail");

    private final SubscriptionReportService service;

    public SubscriptionReportController(SubscriptionReportService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<SubscriptionView> findSubscriptions(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SubscriptionStatus status,
            @RequestParam(required = false) Long planId,
            @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        String text = search == null || search.isBlank() ? null : search.strip();
        return PageResponse.from(service.findSubscriptions(new SubscriptionFilter(text, status, planId),
                ListRequests.checked(pageable, SORT_FIELDS)));
    }

    @GetMapping("/plans")
    public List<PlanSummary> getPlanSummaries() {
        return service.getPlanSummaries();
    }

    @PostMapping("/{id}/cancel")
    public SubscriptionView cancel(@PathVariable long id, Principal admin) {
        return service.cancel(id, admin.getName());
    }
}
