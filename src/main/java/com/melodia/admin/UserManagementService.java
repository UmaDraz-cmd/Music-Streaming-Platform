package com.melodia.admin;

import java.time.Clock;
import java.util.function.Consumer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.UpdateUserRequest;
import com.melodia.admin.dto.UserFilter;
import com.melodia.admin.dto.UserView;

/**
 * The rules for managing users. Each change and its audit record share one transaction, so both are saved or neither
 * is. The record is written first: if it fails, the change never starts.
 */
@Service
public class UserManagementService {

    private final UserDirectory users;
    private final AuditLogRepository auditLog;
    private final Clock clock;

    public UserManagementService(UserDirectory users, AuditLogRepository auditLog, Clock clock) {
        this.users = users;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    public Page<UserView> findUsers(UserFilter filter, Pageable pageable) {
        return users.find(filter, pageable);
    }

    /** Uses the same filters as the list, so the file holds the same users. */
    public void exportUsers(UserFilter filter, Consumer<UserView> action) {
        users.forEach(filter, action);
    }

    public UserView getUser(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional
    public UserView updateUser(long id, UpdateUserRequest request, String admin) {
        UserView user = getUser(id);
        refuseOwnAccount(user, admin);

        if (request.role() != null && request.role() != user.role()) {
            record(admin, AuditAction.ROLE_CHANGED, user, user.role() + " to " + request.role());
            users.changeRole(id, request.role());
        }
        if (request.enabled() != null && request.enabled() != user.enabled()) {
            record(admin, request.enabled() ? AuditAction.USER_ENABLED : AuditAction.USER_SUSPENDED, user, null);
            users.setEnabled(id, request.enabled());
        }
        return getUser(id);
    }

    @Transactional
    public void deleteUser(long id, String admin) {
        UserView user = getUser(id);
        refuseOwnAccount(user, admin);
        if (user.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Suspend the user before deleting");
        }
        record(admin, AuditAction.USER_DELETED, user, null);
        users.delete(id);
    }

    /** Also means at least one admin always remains: the one making the change. */
    private void refuseOwnAccount(UserView user, String admin) {
        if (user.email().equalsIgnoreCase(admin)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot change your own account here");
        }
    }

    private void record(String admin, AuditAction action, UserView user, String change) {
        String details = change == null ? user.email() : user.email() + ": " + change;
        auditLog.save(new AuditLog(admin, action, "USER", user.id(), details, clock.instant()));
    }
}
