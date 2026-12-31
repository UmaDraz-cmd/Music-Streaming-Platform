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
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.PlanName;
import com.melodia.admin.dto.PlanStatusCount;
import com.melodia.admin.dto.PlanSummary;
import com.melodia.admin.dto.SubscriptionStatus;
import com.melodia.admin.dto.SubscriptionView;

class SubscriptionReportServiceTests {

    private static final String ADMIN = "boss@example.com";
    private static final long ACTIVE = 1;
    private static final long PAST_DUE = 10;
    private static final long CANCELLED = 12;
    private static final long PENDING = 19;
    private static final long EXPIRED = 21;

    private final Instant now = Instant.parse("2026-12-31T20:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneId.of("Asia/Karachi"));
    private final SampleSubscriptions subscriptions = spy(new SampleSubscriptions(clock));
    private final AuditLogRepository auditLog = mock(AuditLogRepository.class);
    private final SubscriptionReportService service = new SubscriptionReportService(subscriptions, subscriptions,
            auditLog, clock);

    @Test
    void everyPlanShowsEveryStatusEvenWhenItIsZero() {
        SubscriptionRecords records = mock(SubscriptionRecords.class);
        when(records.findPlans()).thenReturn(List.of(new PlanName(1, "Premium"), new PlanName(2, "Family")));
        when(records.countByPlanAndStatus()).thenReturn(List.of(
                new PlanStatusCount(1, SubscriptionStatus.ACTIVE, 7),
                new PlanStatusCount(1, SubscriptionStatus.EXPIRED, 2)));

        assertThat(new SubscriptionReportService(records, subscriptions, auditLog, clock).getPlanSummaries())
                .containsExactly(
                        new PlanSummary(1, "Premium", Map.of(SubscriptionStatus.PENDING, 0L,
                                SubscriptionStatus.ACTIVE, 7L, SubscriptionStatus.PAST_DUE, 0L,
                                SubscriptionStatus.CANCELLED, 0L, SubscriptionStatus.EXPIRED, 2L)),
                        new PlanSummary(2, "Family", Map.of(SubscriptionStatus.PENDING, 0L,
                                SubscriptionStatus.ACTIVE, 0L, SubscriptionStatus.PAST_DUE, 0L,
                                SubscriptionStatus.CANCELLED, 0L, SubscriptionStatus.EXPIRED, 0L)));
    }

    @Test
    void activeNumbersAgreeWithTheDashboard() {
        DashboardStats dashboard = new SampleDashboardStats(new SampleUserDirectory(clock),
                new SamplePayments(clock), subscriptions);
        service.cancel(ACTIVE, ADMIN);

        long active = service.getPlanSummaries().stream()
                .mapToLong(plan -> plan.countByStatus().get(SubscriptionStatus.ACTIVE)).sum();

        assertThat(active).isEqualTo(15).isEqualTo(dashboard.countActiveSubscribers());
    }

    @Test
    void cancellingIsDoneByBillingAndRecorded() {
        SubscriptionView before = subscriptions.findById(ACTIVE).orElseThrow();

        SubscriptionView after = service.cancel(ACTIVE, ADMIN);

        assertThat(after.status()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(after.renewsAt()).isEqualTo(before.renewsAt()).isAfter(now);
        verify(subscriptions).cancel(ACTIVE);
        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLog).save(saved.capture());
        assertThat(saved.getValue().getActor()).isEqualTo(ADMIN);
        assertThat(saved.getValue().getAction()).isEqualTo(AuditAction.SUBSCRIPTION_CANCELLED);
        assertThat(saved.getValue().getTargetType()).isEqualTo("SUBSCRIPTION");
        assertThat(saved.getValue().getTargetId()).isEqualTo(ACTIVE);
        assertThat(saved.getValue().getDetails()).isEqualTo("bilal.ahmed.1@example.com: Premium");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(now);
    }

    @Test
    void latePayerCanBeCancelled() {
        assertThat(service.cancel(PAST_DUE, ADMIN).status()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @ParameterizedTest
    @ValueSource(longs = { CANCELLED, PENDING, EXPIRED, 999 })
    void otherSubscriptionsCannotBeCancelled(long id) {
        assertThatThrownBy(() -> service.cancel(id, ADMIN)).isInstanceOf(ResponseStatusException.class);

        verify(subscriptions, never()).cancel(anyLong());
        verify(auditLog, never()).save(any());
    }

    @Test
    void nothingIsCancelledIfTheAuditRecordCannotBeSaved() {
        doThrow(new IllegalStateException("database problem")).when(auditLog).save(any());

        assertThatThrownBy(() -> service.cancel(ACTIVE, ADMIN)).hasMessage("database problem");

        verify(subscriptions, never()).cancel(anyLong());
    }
}
