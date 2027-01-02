package com.melodia.account;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Manages user registration, profiles, role changes, suspension (with session expiry), deletion, and exports. */
@Service
public class UserService {

    static final int EXPORT_BATCH_SIZE = 200;
    private static final Sort OLDEST_FIRST = Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final SessionInvalidationService sessionInvalidation;
    private final Clock clock;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
            SessionInvalidationService sessionInvalidation, Clock clock) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.sessionInvalidation = sessionInvalidation;
        this.clock = clock;
    }

    @Transactional
    public User register(String email, String displayName, String rawPassword) {
        String normalizedEmail = User.normalizeEmail(email);
        if (users.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Role userRole = roles.findByName(RoleName.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("ROLE_USER is missing from the roles table"));
        User user = new User(normalizedEmail, displayName, passwordEncoder.encode(rawPassword), userRole, true,
                clock.instant());
        return users.save(user);
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        String normalizedEmail = User.normalizeEmail(email);
        return users.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(long id) {
        return users.findWithRoleById(id);
    }

    @Transactional
    public User updateDisplayName(String email, String displayName) {
        User user = getByEmail(email);
        user.setDisplayName(displayName);
        return users.save(user);
    }

    @Transactional(readOnly = true)
    public Page<User> find(String search, RoleName role, Boolean enabled, Pageable pageable) {
        return users.findAll(AccountSpecifications.usersMatching(search, role, enabled), pageable);
    }

    /**
     * Streams every matching user oldest first using keyset batches so exports never load the whole table into memory.
     */
    @Transactional(readOnly = true)
    public void forEach(String search, RoleName role, Boolean enabled, Consumer<User> action) {
        Specification<User> base = AccountSpecifications.usersMatching(search, role, enabled);
        Instant lastCreatedAt = null;
        long lastId = 0;

        while (true) {
            Specification<User> batchSpec = lastCreatedAt == null
                    ? base
                    : base.and(AccountSpecifications.usersAfter(lastCreatedAt, lastId));
            Page<User> batch = users.findAll(batchSpec, PageRequest.of(0, EXPORT_BATCH_SIZE, OLDEST_FIRST));
            if (batch.isEmpty()) {
                return;
            }
            for (User user : batch.getContent()) {
                action.accept(user);
                lastCreatedAt = user.getCreatedAt();
                lastId = user.getId();
            }
            if (batch.getNumberOfElements() < EXPORT_BATCH_SIZE) {
                return;
            }
        }
    }

    @Transactional(readOnly = true)
    public long count() {
        return users.count();
    }

    @Transactional(readOnly = true)
    public long countCreatedSince(Instant start) {
        return users.countByCreatedAtGreaterThanEqual(start);
    }

    @Transactional
    public void changeRole(long id, RoleName roleName) {
        User user = requireUser(id);
        Role role = roles.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role not found: " + roleName));
        user.setRole(role);
        users.save(user);
    }

    @Transactional
    public void setEnabled(long id, boolean enabled) {
        User user = requireUser(id);
        user.setEnabled(enabled);
        users.save(user);
        if (!enabled) {
            sessionInvalidation.expireSessions(user.getEmail());
        }
    }

    @Transactional
    public void delete(long id) {
        User user = requireUser(id);
        sessionInvalidation.expireSessions(user.getEmail());
        users.delete(user);
    }

    private User requireUser(long id) {
        return users.findWithRoleById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
