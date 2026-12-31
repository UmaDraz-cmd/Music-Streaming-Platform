package com.melodia.admin;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.MonthlyRevenue;
import com.melodia.admin.dto.PaymentStatus;
import com.melodia.admin.dto.PaymentView;
import com.melodia.common.dto.PageResponse;

@RestController
@RequestMapping("/admin/api/payments")
public class PaymentReportController {

    private static final List<String> SORT_FIELDS = List.of("createdAt", "amountCents", "userEmail");
    private static final int MAX_MONTHS = 12;

    private final PaymentReportService service;

    public PaymentReportController(PaymentReportService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<PaymentView> findPayments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The from date must not be after the to date");
        }
        String text = search == null || search.isBlank() ? null : search.strip();
        return PageResponse.from(
                service.findPayments(text, status, from, to, ListRequests.checked(pageable, SORT_FIELDS)));
    }

    @GetMapping("/revenue")
    public List<MonthlyRevenue> getRevenue(@RequestParam(defaultValue = "6") int months) {
        if (months < 1 || months > MAX_MONTHS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose between 1 and 12 months");
        }
        return service.getRevenue(months);
    }

    @PostMapping("/{id}/refund")
    public PaymentView refund(@PathVariable long id, Principal admin) {
        return service.refund(id, admin.getName());
    }
}
