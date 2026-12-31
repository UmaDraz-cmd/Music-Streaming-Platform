package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.TestcontainersConfiguration;

/** Uses a real PostgreSQL database to check that a refund and its audit record always go together. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RefundDatabaseTests {

    private static final String ADMIN = "boss@example.com";

    @Autowired
    private PaymentReportService service;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoSpyBean
    private SamplePayments payments;

    @BeforeEach
    void emptyTheLog() {
        jdbc.update("DELETE FROM audit_log");
    }

    @Test
    void whenManyAdminsRefundTogetherOnlyOneSucceedsAndIsRecorded() throws Exception {
        Callable<Boolean> refund = () -> {
            try {
                service.refund(2, ADMIN);
                return true;
            } catch (ResponseStatusException refused) {
                return false;
            }
        };
        int successes = 0;
        try (ExecutorService admins = Executors.newFixedThreadPool(8)) {
            for (Future<Boolean> result : admins.invokeAll(List.of(refund, refund, refund, refund, refund, refund,
                    refund, refund))) {
                successes += result.get() ? 1 : 0;
            }
        }

        assertThat(successes).isEqualTo(1);
        assertThat(recordsFor(2)).isEqualTo(1);
    }

    @Test
    void ifSomeoneElseRefundedFirstNothingIsLogged() {
        doReturn(false).when(payments).refund(3);

        assertThatThrownBy(() -> service.refund(3, ADMIN)).hasMessageContaining("already refunded");

        assertThat(recordsFor(3)).isZero();
    }

    @Test
    void ifBillingFailsNothingIsLogged() {
        doThrow(new IllegalStateException("provider problem")).when(payments).refund(4);

        assertThatThrownBy(() -> service.refund(4, ADMIN)).hasMessage("provider problem");

        assertThat(recordsFor(4)).isZero();
    }

    private long recordsFor(long paymentId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM audit_log WHERE action = 'PAYMENT_REFUNDED' AND target_id = ?", Long.class,
                paymentId);
    }
}
