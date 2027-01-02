package com.melodia.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetails;

class SessionInvalidationServiceTests {

    @Test
    void expiresAllSessionsForMatchingEmailIgnoringCaseAndLeavesOthersActive() {
        SessionRegistry registry = new SessionRegistryImpl();
        UserDetails alice = org.springframework.security.core.userdetails.User.withUsername("alice@example.com")
                .password("hashed").roles("USER").build();
        UserDetails bob = org.springframework.security.core.userdetails.User.withUsername("bob@example.com")
                .password("hashed").roles("USER").build();

        registry.registerNewSession("alice-s1", alice);
        registry.registerNewSession("alice-s2", alice);
        registry.registerNewSession("bob-s1", bob);

        SessionInvalidationService service = new SessionInvalidationService(registry);
        int expired = service.expireSessions("  ALICE@Example.com ");

        assertThat(expired).isEqualTo(2);
        assertThat(registry.getAllSessions(alice, true)).allMatch(SessionInformation::isExpired);
        assertThat(registry.getAllSessions(bob, true)).extracting(SessionInformation::isExpired)
                .isEqualTo(List.of(false));
    }

    @Test
    void ignoresBlankOrUnknownEmails() {
        SessionInvalidationService service = new SessionInvalidationService(new SessionRegistryImpl());
        assertThat(service.expireSessions(null)).isZero();
        assertThat(service.expireSessions("   ")).isZero();
        assertThat(service.expireSessions("nobody@example.com")).isZero();
    }
}
