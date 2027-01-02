package com.melodia.account;

import java.util.List;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

/**
 * Expires open HTTP sessions belonging to a user when they are suspended or deleted.
 *
 * <p>For live HTTP requests to be tracked here, {@code common/config/SecurityConfig} must wire the shared
 * {@link SessionRegistry} bean into {@code sessionManagement(...)} (plus register an {@code HttpSessionEventPublisher}).
 */
@Service
public class SessionInvalidationService {

    private final SessionRegistry sessionRegistry;

    public SessionInvalidationService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public int expireSessions(String email) {
        if (email == null || email.isBlank()) {
            return 0;
        }
        String target = User.normalizeEmail(email);
        int expired = 0;
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (!matchesEmail(principal, target)) {
                continue;
            }
            List<SessionInformation> sessions = sessionRegistry.getAllSessions(principal, false);
            for (SessionInformation session : sessions) {
                session.expireNow();
                expired++;
            }
        }
        return expired;
    }

    private static boolean matchesEmail(Object principal, String targetEmail) {
        if (principal instanceof UserDetails details) {
            return User.normalizeEmail(details.getUsername()).equals(targetEmail);
        }
        if (principal instanceof String username) {
            return User.normalizeEmail(username).equals(targetEmail);
        }
        return false;
    }
}
