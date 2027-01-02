package com.melodia.account.dto;

import java.time.Instant;

import com.melodia.account.RoleName;
import com.melodia.account.User;

/** Public profile shape for the signed-in user. Never includes the password hash. */
public record UserProfileResponse(
        long id,
        String email,
        String displayName,
        RoleName role,
        boolean enabled,
        Instant createdAt) {

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(user.getId(), user.getEmail(), user.getDisplayName(),
                user.getRole().getName(), user.isEnabled(), user.getCreatedAt());
    }
}
