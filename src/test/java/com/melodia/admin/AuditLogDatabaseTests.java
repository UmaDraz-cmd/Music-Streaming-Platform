package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.melodia.TestcontainersConfiguration;
import com.melodia.admin.dto.UpdateUserRequest;
import com.melodia.admin.dto.UserRole;

/** Uses a real PostgreSQL database to check what is really saved. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AuditLogDatabaseTests {

    @Autowired
    private UserManagementService service;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoSpyBean
    private UserDirectory users;

    @BeforeEach
    void emptyTheLog() {
        jdbc.update("DELETE FROM audit_log");
    }

    @Test
    void aChangeIsSavedInTheAuditLog() {
        service.updateUser(12, new UpdateUserRequest(UserRole.ROLE_ADMIN, null), "boss@example.com");

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_log");
        assertThat(row).containsEntry("actor", "boss@example.com")
                .containsEntry("action", "ROLE_CHANGED")
                .containsEntry("target_type", "USER")
                .containsEntry("target_id", 12L);
        assertThat((String) row.get("details")).endsWith("ROLE_USER to ROLE_ADMIN");
        assertThat(row.get("created_at")).isNotNull();
    }

    @Test
    void ifTheChangeFailsNothingIsLogged() {
        doThrow(new IllegalStateException("database problem")).when(users).setEnabled(13, false);

        assertThatThrownBy(() -> service.updateUser(13, new UpdateUserRequest(null, false), "boss@example.com"))
                .hasMessage("database problem");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Long.class)).isZero();
    }
}
