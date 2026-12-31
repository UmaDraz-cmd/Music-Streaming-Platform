package com.melodia.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.MonthlyRevenue;
import com.melodia.admin.dto.PaymentFilter;
import com.melodia.admin.dto.PaymentStatus;
import com.melodia.admin.dto.PaymentView;

/** The rules for the payment list, the revenue numbers and refunds. Days and months are in Pakistan time. */
@Service
public class PaymentReportService {

    private final PaymentRecords payments;
    private final BillingActions billing;
    private final AuditLogRepository auditLog;
    private final Clock clock;

    public PaymentReportService(PaymentRecords payments, BillingActions billing, AuditLogRepository auditLog,
            Clock clock) {
        this.payments = payments;
        this.billing = billing;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    /** Both dates are included. Any filter may be null. */
    public Page<PaymentView> findPayments(String search, PaymentStatus status, LocalDate from, LocalDate to,
            Pageable pageable) {
        return payments.find(filterOf(search, status, from, to), pageable);
    }

    /** Uses the same filters as the list, so the file holds the same payments. */
    public void exportPayments(String search, PaymentStatus status, LocalDate from, LocalDate to,
            Consumer<PaymentView> action) {
        payments.forEach(filterOf(search, status, from, to), action);
    }

    /** The last months, oldest first, ending with the current one. */
    public List<MonthlyRevenue> getRevenue(int months) {
        YearMonth thisMonth = YearMonth.now(clock);
        return IntStream.range(0, months)
                .mapToObj(i -> revenueOf(thisMonth.minusMonths(months - 1 - i)))
                .toList();
    }

    /**
     * The audit record is written first: if it fails, no money moves. If billing refuses, the exception undoes the
     * record too.
     */
    @Transactional
    public PaymentView refund(long id, String admin) {
        PaymentView payment = getPayment(id);
        if (payment.status() == PaymentStatus.REFUNDED) {
            throw alreadyRefunded();
        }
        if (payment.status() != PaymentStatus.SUCCEEDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a successful payment can be refunded");
        }
        auditLog.save(new AuditLog(admin, AuditAction.PAYMENT_REFUNDED, "PAYMENT", id,
                payment.userEmail() + ": " + payment.amountCents() + " cents", clock.instant()));
        if (!billing.refund(id)) {
            throw alreadyRefunded();
        }
        return getPayment(id);
    }

    private PaymentFilter filterOf(String search, PaymentStatus status, LocalDate from, LocalDate to) {
        Instant start = from == null ? null : startOf(from);
        Instant end = to == null ? null : startOf(to.plusDays(1));
        return new PaymentFilter(search, status, start, end);
    }

    private MonthlyRevenue revenueOf(YearMonth month) {
        Instant start = startOf(month.atDay(1));
        Instant end = startOf(month.plusMonths(1).atDay(1));
        long received = payments.sumReceivedCents(start, end);
        long refunded = payments.sumRefundedCents(start, end);
        return new MonthlyRevenue(month, received, refunded, received - refunded);
    }

    private PaymentView getPayment(long id) {
        return payments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(clock.getZone()).toInstant();
    }

    private static ResponseStatusException alreadyRefunded() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This payment was already refunded");
    }
}
