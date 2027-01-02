package com.melodia.account;

import java.time.Instant;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

/**
 * Shared JPA specifications for safe filtering in PostgreSQL without nullable parameter typing issues and with
 * escaped LIKE wildcards.
 */
final class AccountSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private AccountSpecifications() {
    }

    static Specification<User> usersMatching(String search, RoleName role, Boolean enabled) {
        return (root, query, cb) -> {
            Predicate predicate = cb.conjunction();
            String cleaned = cleanSearch(search);
            if (cleaned != null) {
                String pattern = containsPattern(cleaned);
                predicate = cb.and(predicate, cb.or(
                        likeIgnoreCase(cb, root.get("email"), pattern),
                        likeIgnoreCase(cb, root.get("displayName"), pattern)));
            }
            if (role != null) {
                predicate = cb.and(predicate, cb.equal(root.get("role").get("name"), role));
            }
            if (enabled != null) {
                predicate = cb.and(predicate, cb.equal(root.get("enabled"), enabled));
            }
            return predicate;
        };
    }

    static Specification<User> usersAfter(Instant lastCreatedAt, long lastId) {
        return (root, query, cb) -> cb.or(
                cb.greaterThan(root.get("createdAt"), lastCreatedAt),
                cb.and(cb.equal(root.get("createdAt"), lastCreatedAt), cb.greaterThan(root.get("id"), lastId)));
    }

    static Specification<Payment> paymentsMatching(String search, PaymentStatus status, Instant start, Instant end) {
        return (root, query, cb) -> {
            Predicate predicate = cb.conjunction();
            String cleaned = cleanSearch(search);
            if (cleaned != null) {
                String pattern = containsPattern(cleaned);
                predicate = cb.and(predicate, cb.or(
                        likeIgnoreCase(cb, root.get("user").get("email"), pattern),
                        likeIgnoreCase(cb, root.get("providerRef"), pattern)));
            }
            if (status != null) {
                predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            }
            if (start != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("createdAt"), start));
            }
            if (end != null) {
                predicate = cb.and(predicate, cb.lessThan(root.get("createdAt"), end));
            }
            return predicate;
        };
    }

    static Specification<Payment> paymentsAfter(Instant lastCreatedAt, long lastId) {
        return (root, query, cb) -> cb.or(
                cb.greaterThan(root.get("createdAt"), lastCreatedAt),
                cb.and(cb.equal(root.get("createdAt"), lastCreatedAt), cb.greaterThan(root.get("id"), lastId)));
    }

    static Specification<Subscription> subscriptionsMatching(String search, SubscriptionStatus status, Long planId) {
        return (root, query, cb) -> {
            Predicate predicate = cb.conjunction();
            String cleaned = cleanSearch(search);
            if (cleaned != null) {
                String pattern = containsPattern(cleaned);
                predicate = cb.and(predicate, likeIgnoreCase(cb, root.get("user").get("email"), pattern));
            }
            if (status != null) {
                predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            }
            if (planId != null) {
                predicate = cb.and(predicate, cb.equal(root.get("plan").get("id"), planId));
            }
            return predicate;
        };
    }

    private static Predicate likeIgnoreCase(CriteriaBuilder cb, Expression<String> column, String pattern) {
        return cb.like(cb.lower(column), pattern, LIKE_ESCAPE);
    }

    private static String cleanSearch(String search) {
        return search == null || search.isBlank() ? null : search.strip();
    }

    private static String containsPattern(String text) {
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
