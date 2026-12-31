package com.melodia.admin.dto;

import java.time.Instant;

/** What an admin may see about a user. It has no password hash, so one can never be sent. */
public record UserView(
        long id,
        String email,
        String displayName,
        UserRole role,
        boolean enabled,
        Instant createdAt) {
}
