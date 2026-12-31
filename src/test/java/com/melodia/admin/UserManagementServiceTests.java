package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.melodia.admin.dto.UpdateUserRequest;
import com.melodia.admin.dto.UserRole;

class UserManagementServiceTests {

    private static final String ADMIN = "boss@example.com";
    private static final long ACTIVE_USER = 5;
    private static final long SUSPENDED_USER = 10;

    private final Instant now = Instant.parse("2026-12-31T17:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneId.of("Asia/Karachi"));
    private final UserDirectory users = new SampleUserDirectory(clock);
    private final AuditLogRepository auditLog = mock(AuditLogRepository.class);
    private final UserManagementService service = new UserManagementService(users, auditLog, clock);

    @Test
    void suspendingAUserIsRecorded() {
        assertThat(service.updateUser(ACTIVE_USER, new UpdateUserRequest(null, false), ADMIN).enabled()).isFalse();

        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLog).save(saved.capture());
        assertThat(saved.getValue().getActor()).isEqualTo(ADMIN);
        assertThat(saved.getValue().getAction()).isEqualTo(AuditAction.USER_SUSPENDED);
        assertThat(saved.getValue().getTargetId()).isEqualTo(ACTIVE_USER);
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(now);
    }

    @Test
    void changingNothingIsNotRecorded() {
        service.updateUser(ACTIVE_USER, new UpdateUserRequest(UserRole.ROLE_USER, true), ADMIN);

        verify(auditLog, never()).save(any());
    }

    @Test
    void adminCannotChangeOrDeleteTheirOwnAccount() {
        String self = users.findById(1).orElseThrow().email();

        assertThatThrownBy(() -> service.updateUser(1, new UpdateUserRequest(UserRole.ROLE_USER, null), self))
                .hasMessageContaining("your own account");
        assertThatThrownBy(() -> service.deleteUser(1, self.toUpperCase()))
                .hasMessageContaining("your own account");
        assertThat(users.findById(1).orElseThrow().role()).isEqualTo(UserRole.ROLE_ADMIN);
        verify(auditLog, never()).save(any());
    }

    @Test
    void onlyASuspendedUserCanBeDeleted() {
        assertThatThrownBy(() -> service.deleteUser(ACTIVE_USER, ADMIN)).hasMessageContaining("Suspend");
        service.deleteUser(SUSPENDED_USER, ADMIN);

        assertThat(users.findById(ACTIVE_USER)).isPresent();
        assertThat(users.findById(SUSPENDED_USER)).isEmpty();
    }
}
