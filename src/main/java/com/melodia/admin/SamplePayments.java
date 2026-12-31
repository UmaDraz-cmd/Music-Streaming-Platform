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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.melodia.admin.dto.PaymentFilter;
import com.melodia.admin.dto.PaymentStatus;
import com.melodia.admin.dto.PaymentView;

/**
 * Made-up payments kept in memory until the billing module is ready: 60 of them, one every 36 hours, ending when the
 * app starts. No real money moves. A restart brings them all back.
 */
@Component
public class SamplePayments implements PaymentRecords, BillingActions {

    static final int COUNT = 60;

    private final Map<Long, PaymentView> payments = new ConcurrentHashMap<>();
    private final Clock clock;

    public SamplePayments(Clock clock) {
        this.clock = clock;
        Instant now = clock.instant();
        for (int i = 1; i <= COUNT; i++) {
            Instant createdAt = sampleDate(i, now);
            PaymentStatus status = sampleStatus(i);
            Instant refundedAt = status == PaymentStatus.REFUNDED ? createdAt.plus(2, ChronoUnit.DAYS) : null;
            int userId = (i - 1) % SampleUserDirectory.SUBSCRIBERS + 1;
            payments.put((long) i, new PaymentView(i, userId, SampleUserDirectory.emailOf(userId), userId,
                    isFamily(i) ? 149900 : 99900, status, "sample_pay_" + i, createdAt, refundedAt));
        }
    }

    @Override
    public Page<PaymentView> find(PaymentFilter filter, Pageable pageable) {
        List<PaymentView> matches = matching(filter).sorted(comparator(pageable.getSort())).toList();
        List<PaymentView> page = matches.stream().skip(pageable.getOffset()).limit(pageable.getPageSize()).toList();
        return new PageImpl<>(page, pageable, matches.size());
    }

    @Override
    public void forEach(PaymentFilter filter, Consumer<PaymentView> action) {
        matching(filter).sorted(comparator(Sort.by("createdAt", "id"))).forEach(action);
    }

    private Stream<PaymentView> matching(PaymentFilter filter) {
        return payments.values().stream()
                .filter(payment -> filter.search() == null
                        || contains(payment.userEmail(), filter.search())
                        || contains(payment.providerRef(), filter.search()))
                .filter(payment -> filter.status() == null || payment.status() == filter.status())
                .filter(payment -> filter.start() == null || !payment.createdAt().isBefore(filter.start()))
                .filter(payment -> filter.end() == null || payment.createdAt().isBefore(filter.end()));
    }

    @Override
    public Optional<PaymentView> findById(long id) {
        return Optional.ofNullable(payments.get(id));
    }

    @Override
    public long sumReceivedCents(Instant start, Instant end) {
        return sum(start, end, payment -> payment.status() == PaymentStatus.SUCCEEDED
                || payment.status() == PaymentStatus.REFUNDED ? payment.createdAt() : null);
    }

    @Override
    public long sumRefundedCents(Instant start, Instant end) {
        return sum(start, end, PaymentView::refundedAt);
    }

    /** The map runs this one at a time for each payment, so only one of two requests can win. */
    @Override
    public boolean refund(long paymentId) {
        AtomicBoolean refunded = new AtomicBoolean();
        payments.computeIfPresent(paymentId, (key, payment) -> {
            if (payment.status() != PaymentStatus.SUCCEEDED) {
                return payment;
            }
            refunded.set(true);
            return new PaymentView(payment.id(), payment.userId(), payment.userEmail(), payment.subscriptionId(),
                    payment.amountCents(), PaymentStatus.REFUNDED, payment.providerRef(), payment.createdAt(),
                    clock.instant());
        });
        return refunded.get();
    }

    static Instant sampleDate(int i, Instant now) {
        return now.minus((COUNT - i) * 36L, ChronoUnit.HOURS);
    }

    static boolean isFamily(int i) {
        return i % 4 == 0;
    }

    static PaymentStatus sampleStatus(int i) {
        if (i == COUNT - 1) {
            return PaymentStatus.PENDING;
        }
        if (i % 10 == 0) {
            return PaymentStatus.FAILED;
        }
        return i % 15 == 7 ? PaymentStatus.REFUNDED : PaymentStatus.SUCCEEDED;
    }

    /** Adds up the payments whose date is in the period. A null date means "do not count this one". */
    private long sum(Instant start, Instant end, Function<PaymentView, Instant> date) {
        return payments.values().stream()
                .filter(payment -> {
                    Instant when = date.apply(payment);
                    return when != null && !when.isBefore(start) && when.isBefore(end);
                })
                .mapToLong(PaymentView::amountCents)
                .sum();
    }

    private static boolean contains(String text, String search) {
        return text.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT));
    }

    private static Comparator<PaymentView> comparator(Sort sort) {
        Comparator<PaymentView> result = (a, b) -> 0;
        for (Sort.Order order : sort) {
            Comparator<PaymentView> next = switch (order.getProperty()) {
                case "id" -> Comparator.comparing(PaymentView::id);
                case "createdAt" -> Comparator.comparing(PaymentView::createdAt);
                case "amountCents" -> Comparator.comparing(PaymentView::amountCents);
                case "userEmail" -> Comparator.comparing(PaymentView::userEmail);
                default -> throw new IllegalArgumentException("Cannot sort by " + order.getProperty());
            };
            result = result.thenComparing(order.isAscending() ? next : next.reversed());
        }
        return result;
    }
}
