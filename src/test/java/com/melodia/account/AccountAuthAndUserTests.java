package com.melodia.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.TestcontainersConfiguration;

/** Integration tests against PostgreSQL for registration, login lookup, search/export, suspension, and deletion. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AccountAuthAndUserTests {

    @Autowired
    private UserService userService;

    @Autowired
    private AccountUserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanTables() {
        jdbc.update("DELETE FROM payments");
        jdbc.update("DELETE FROM subscriptions");
        jdbc.update("DELETE FROM users");
    }

    @Test
    void registersWithNormalizedEmailHashedPasswordAndDefaultUserRole() {
        User created = userService.register("  Ayesha@Example.COM ", "Ayesha Khan", "StrongPass1!");

        assertThat(created.getEmail()).isEqualTo("ayesha@example.com");
        assertThat(created.getDisplayName()).isEqualTo("Ayesha Khan");
        assertThat(created.getPasswordHash()).isNotEqualTo("StrongPass1!");
        assertThat(passwordEncoder.matches("StrongPass1!", created.getPasswordHash())).isTrue();
        assertThat(created.getRole().getName()).isEqualTo(RoleName.ROLE_USER);
        assertThat(created.isEnabled()).isTrue();

        assertThatThrownBy(() -> userService.register("ayesha@example.com", "Duplicate", "StrongPass1!"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void suspendingUserDisablesLoginAndExpiresOpenSession() {
        User user = userService.register("bilal@example.com", "Bilal", "StrongPass1!");
        UserDetails before = userDetailsService.loadUserByUsername("BILAL@example.com");
        assertThat(before.isEnabled()).isTrue();
        assertThat(before.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");

        sessionRegistry.registerNewSession("sess-bilal", before);
        userService.setEnabled(user.getId(), false);

        assertThat(sessionRegistry.getSessionInformation("sess-bilal").isExpired()).isTrue();
        assertThat(userDetailsService.loadUserByUsername("bilal@example.com").isEnabled()).isFalse();
    }

    @Test
    void searchEscapesWildcardsAndExportStreamsOldestFirst() {
        User first = userService.register("first@example.com", "100% Listener", "StrongPass1!");
        User second = userService.register("second@example.com", "1000 Listener", "StrongPass1!");

        Page<User> found = userService.find("100%", null, null, PageRequest.of(0, 10, Sort.by("createdAt")));
        assertThat(found.getContent()).extracting(User::getId).containsExactly(first.getId());

        List<Long> exportedIds = new ArrayList<>();
        userService.forEach(null, null, null, u -> exportedIds.add(u.getId()));
        assertThat(exportedIds).containsExactly(first.getId(), second.getId());
    }

    @Test
    void roleChangeAndPermanentDeleteWorkAgainstDatabase() {
        User user = userService.register("admin.candidate@example.com", "Candidate", "StrongPass1!");
        userService.changeRole(user.getId(), RoleName.ROLE_ADMIN);

        UserDetails loaded = userDetailsService.loadUserByUsername("admin.candidate@example.com");
        assertThat(loaded.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");

        userService.delete(user.getId());
        assertThat(userService.count()).isZero();
    }
}
