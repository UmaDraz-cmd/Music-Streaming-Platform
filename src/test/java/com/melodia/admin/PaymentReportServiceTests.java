package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.MonthlyRevenue;
import com.melodia.admin.dto.PaymentFilter;
import com.melodia.admin.dto.PaymentStatus;
import com.melodia.admin.dto.PaymentView;

class PaymentReportServiceTests {

    private static final String ADMIN = "boss@example.com";
    private static final long SUCCESSFUL = 1;
    private static final long ALREADY_REFUNDED = 7;
    private static final long FAILED = 10;
    private static final long PENDING = 59;

    // 1 January 2027, 1 AM in Pakistan. In UTC it is still 31 December.
    private final Instant now = Instant.parse("2026-12-31T20:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneId.of("Asia/Karachi"));
    private final SamplePayments payments = spy(new SamplePayments(clock));
    private final AuditLogRepository auditLog = mock(AuditLogRepository.class);
    private final PaymentReportService service = new PaymentReportService(payments, payments, auditLog, clock);

    @Test
    void revenueIsReceivedMinusRefundedForEachPakistanMonth() {
        PaymentRecords records = mock(PaymentRecords.class);
        Instant december = Instant.parse("2026-11-30T19:00:00Z");
        Instant january = Instant.parse("2026-12-31T19:00:00Z");
        Instant february = Instant.parse("2027-01-31T19:00:00Z");
        when(records.sumReceivedCents(december, january)).thenReturn(5000L);
        when(records.sumRefundedCents(december, january)).thenReturn(1000L);
        when(records.sumRefundedCents(january, february)).thenReturn(700L);

        assertThat(new PaymentReportService(records, payments, auditLog, clock).getRevenue(2)).containsExactly(
                new MonthlyRevenue(YearMonth.of(2026, 12), 5000, 1000, 4000),
                new MonthlyRevenue(YearMonth.of(2027, 1), 0, 700, -700));
    }

    @Test
    void refundLowersThisMonthAndLeavesTheOldMonthAlone() {
        MonthlyRevenue decemberBefore = service.getRevenue(2).get(0);
        MonthlyRevenue januaryBefore = service.getRevenue(1).get(0);
        long decemberPayment = 45;
        assertThat(payments.findById(decemberPayment).orElseThrow().createdAt())
                .isBetween(Instant.parse("2026-11-30T19:00:00Z"), Instant.parse("2026-12-31T19:00:00Z"));

        long amount = service.refund(decemberPayment, ADMIN).amountCents();

        assertThat(service.getRevenue(2).get(0)).isEqualTo(decemberBefore);
        assertThat(service.getRevenue(1).get(0).netCents()).isEqualTo(januaryBefore.netCents() - amount);
    }

    @Test
    void failedAndPendingPaymentsAreNotRevenue() {
        for (long id : new long[] { FAILED, PENDING }) {
            Instant paidAt = payments.findById(id).orElseThrow().createdAt();
            assertThat(payments.sumReceivedCents(paidAt, paidAt.plusSeconds(1))).isZero();
        }
    }

    @Test
    void dateFiltersIncludeBothDaysInPakistanTime() {
        LocalDate day = LocalDate.of(2026, 12, 15);
        service.findPayments(null, PaymentStatus.FAILED, day, day, PageRequest.of(0, 20));

        verify(payments).find(new PaymentFilter(null, PaymentStatus.FAILED, Instant.parse("2026-12-14T19:00:00Z"),
                Instant.parse("2026-12-15T19:00:00Z")), PageRequest.of(0, 20));
    }

    @Test
    void refundIsDoneByBillingAndRecorded() {
        PaymentView refunded = service.refund(SUCCESSFUL, ADMIN);

        assertThat(refunded.status()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(refunded.refundedAt()).isEqualTo(now);
        verify(payments).refund(SUCCESSFUL);
        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLog).save(saved.capture());
        assertThat(saved.getValue().getActor()).isEqualTo(ADMIN);
        assertThat(saved.getValue().getAction()).isEqualTo(AuditAction.PAYMENT_REFUNDED);
        assertThat(saved.getValue().getTargetType()).isEqualTo("PAYMENT");
        assertThat(saved.getValue().getTargetId()).isEqualTo(SUCCESSFUL);
        assertThat(saved.getValue().getDetails()).isEqualTo("bilal.ahmed.1@example.com: 99900 cents");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(now);
    }

    @ParameterizedTest
    @ValueSource(longs = { ALREADY_REFUNDED, FAILED, PENDING, 999 })
    void otherPaymentsCannotBeRefunded(long id) {
        assertThatThrownBy(() -> service.refund(id, ADMIN))
                .isInstanceOf(ResponseStatusException.class);

        verify(payments, never()).refund(anyLong());
        verify(auditLog, never()).save(any());
    }

    @Test
    void billingRefundsTheSamePaymentOnlyOnce() {
        assertThat(payments.refund(SUCCESSFUL)).isTrue();
        assertThat(payments.refund(SUCCESSFUL)).isFalse();
    }

    @Test
    void noMoneyMovesIfTheAuditRecordCannotBeSaved() {
        doThrow(new IllegalStateException("database problem")).when(auditLog).save(any());

        assertThatThrownBy(() -> service.refund(SUCCESSFUL, ADMIN)).hasMessage("database problem");

        verify(payments, never()).refund(anyLong());
    }
}
