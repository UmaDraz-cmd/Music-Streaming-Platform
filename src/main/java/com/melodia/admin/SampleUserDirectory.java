package com.melodia.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.melodia.admin.dto.UserFilter;
import com.melodia.admin.dto.UserRole;
import com.melodia.admin.dto.UserView;

/**
 * Made-up users kept in memory until the account module is ready. The first 40 each have a subscription and joined the
 * day before their first payment. The last 6 are free users who joined in the last six days. A restart brings them all
 * back.
 */
@Component
public class SampleUserDirectory implements UserDirectory {

    static final int SUBSCRIBERS = 40;
    static final int COUNT = SUBSCRIBERS + 6;

    private static final List<String> NAMES = List.of("Ayesha Khan", "Bilal Ahmed", "Sana Malik", "Hamza Ali",
            "Zara Hussain", "Usman Tariq", "Hira Shah", "Omar Farooq");

    private final Map<Long, UserView> users = new ConcurrentHashMap<>();

    public SampleUserDirectory(Clock clock) {
        Instant now = clock.instant();
        for (int i = 1; i <= COUNT; i++) {
            UserRole role = i <= 2 ? UserRole.ROLE_ADMIN : UserRole.ROLE_USER;
            Instant joined = i <= SUBSCRIBERS
                    ? SamplePayments.sampleDate(i, now).minus(1, ChronoUnit.DAYS)
                    : now.minus(COUNT - i, ChronoUnit.DAYS);
            users.put((long) i, new UserView(i, emailOf(i), nameOf(i), role, i % 10 != 0, joined));
        }
    }

    @Override
    public Page<UserView> find(UserFilter filter, Pageable pageable) {
        List<UserView> matches = matching(filter).sorted(comparator(pageable.getSort())).toList();
        List<UserView> page = matches.stream().skip(pageable.getOffset()).limit(pageable.getPageSize()).toList();
        return new PageImpl<>(page, pageable, matches.size());
    }

    @Override
    public void forEach(UserFilter filter, Consumer<UserView> action) {
        matching(filter).sorted(comparator(Sort.by("createdAt", "id"))).forEach(action);
    }

    @Override
    public long count() {
        return users.size();
    }

    @Override
    public long countCreatedSince(Instant start) {
        return users.values().stream().filter(user -> !user.createdAt().isBefore(start)).count();
    }

    private Stream<UserView> matching(UserFilter filter) {
        return users.values().stream()
                .filter(user -> filter.search() == null
                        || contains(user.email(), filter.search())
                        || contains(user.displayName(), filter.search()))
                .filter(user -> filter.role() == null || user.role() == filter.role())
                .filter(user -> filter.enabled() == null || user.enabled() == filter.enabled());
    }

    @Override
    public Optional<UserView> findById(long id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public void changeRole(long id, UserRole role) {
        users.computeIfPresent(id, (key, user) -> new UserView(user.id(), user.email(), user.displayName(),
                role, user.enabled(), user.createdAt()));
    }

    @Override
    public void setEnabled(long id, boolean enabled) {
        users.computeIfPresent(id, (key, user) -> new UserView(user.id(), user.email(), user.displayName(),
                user.role(), enabled, user.createdAt()));
    }

    @Override
    public void delete(long id) {
        users.remove(id);
    }

    /** The sample payments use the same emails, so both pages show the same people. */
    static String emailOf(int id) {
        return nameOf(id).toLowerCase(Locale.ROOT).replace(' ', '.') + "@example.com";
    }

    private static String nameOf(int id) {
        return NAMES.get(id % NAMES.size()) + " " + id;
    }

    private static boolean contains(String text, String search) {
        return text.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    private static Comparator<UserView> comparator(Sort sort) {
        Comparator<UserView> result = (a, b) -> 0;
        for (Sort.Order order : sort) {
            Comparator<UserView> next = switch (order.getProperty()) {
                case "id" -> Comparator.comparing(UserView::id);
                case "email" -> Comparator.comparing(UserView::email);
                case "displayName" -> Comparator.comparing(UserView::displayName);
                case "createdAt" -> Comparator.comparing(UserView::createdAt);
                default -> throw new IllegalArgumentException("Cannot sort by " + order.getProperty());
            };
            result = result.thenComparing(order.isAscending() ? next : next.reversed());
        }
        return result;
    }
}
