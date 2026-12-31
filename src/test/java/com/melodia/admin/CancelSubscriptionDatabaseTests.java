package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.melodia.TestcontainersConfiguration;

/** Uses a real PostgreSQL database to check that a cancellation and its audit record always go together. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CancelSubscriptionDatabaseTests {

    @Autowired
    private SubscriptionReportService service;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoSpyBean
    private SampleSubscriptions subscriptions;

    @BeforeEach
    void emptyTheLog() {
        jdbc.update("DELETE FROM audit_log");
    }

    @Test
    void aCancellationIsSavedInTheAuditLog() {
        service.cancel(2, "boss@example.com");

        assertThat(jdbc.queryForMap("SELECT * FROM audit_log"))
                .containsEntry("action", "SUBSCRIPTION_CANCELLED")
                .containsEntry("target_type", "SUBSCRIPTION")
                .containsEntry("target_id", 2L);
    }

    @Test
    void ifTheUserCancelledFirstNothingIsLogged() {
        doReturn(false).when(subscriptions).cancel(4);

        assertThatThrownBy(() -> service.cancel(4, "boss@example.com")).hasMessageContaining("can be cancelled");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Long.class)).isZero();
    }
}
