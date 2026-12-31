package com.melodia.admin;

import java.io.IOException;
import java.security.Principal;
import java.time.Clock;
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

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/admin/api/payments")
public class PaymentReportController {

    private static final List<String> SORT_FIELDS = List.of("createdAt", "amountCents", "userEmail");
    private static final int MAX_MONTHS = 12;

    private final PaymentReportService service;
    private final Clock clock;

    public PaymentReportController(PaymentReportService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @GetMapping
    public PageResponse<PaymentView> findPayments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        ListRequests.checkDates(from, to);
        return PageResponse.from(service.findPayments(ListRequests.searchText(search), status, from, to,
                ListRequests.checked(pageable, SORT_FIELDS)));
    }

    /** Takes the same filters as the list, but has no pages: the file holds every match. */
    @GetMapping("/export")
    public void exportPayments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            HttpServletResponse response) throws IOException {
        ListRequests.checkDates(from, to);
        CsvWriter csv = CsvWriter.download(response, "payments-" + LocalDate.now(clock) + ".csv");
        csv.row("Payment ID", "User ID", "User email", "Subscription ID", "Amount (cents)", "Status",
                "Provider reference", "Created at (Pakistan time)", "Refunded at (Pakistan time)");
        service.exportPayments(ListRequests.searchText(search), status, from, to, payment -> csv.row(payment.id(),
                payment.userId(), payment.userEmail(), payment.subscriptionId(), payment.amountCents(),
                payment.status(), payment.providerRef(), CsvWriter.time(payment.createdAt(), clock.getZone()),
                CsvWriter.time(payment.refundedAt(), clock.getZone())));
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
