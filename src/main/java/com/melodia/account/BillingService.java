package com.melodia.account;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Manages checkout, payment confirmation/failure, revenue totals, batched exports, and atomic full refunds. */
@Service
public class BillingService {

    static final int EXPORT_BATCH_SIZE = 200;
    private static final String DEFAULT_CURRENCY = "USD";
    private static final Sort OLDEST_FIRST = Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));
    private static final Instant PG_MIN_INSTANT = Instant.parse("0001-01-01T00:00:00Z");
    private static final Instant PG_MAX_INSTANT = Instant.parse("9999-12-31T00:00:00Z");

    private final PaymentRepository payments;
    private final UserService userService;
    private final PlanService planService;
    private final SubscriptionService subscriptionService;
    private final PaymentGateway paymentGateway;
    private final Clock clock;

    public BillingService(PaymentRepository payments, UserService userService, PlanService planService,
            SubscriptionService subscriptionService, PaymentGateway paymentGateway, Clock clock) {
        this.payments = payments;
        this.userService = userService;
        this.planService = planService;
        this.subscriptionService = subscriptionService;
        this.paymentGateway = paymentGateway;
        this.clock = clock;
    }

    @Transactional
    public Payment startCheckout(String userEmail, long planId) {
        User user = userService.getByEmail(userEmail);
        Plan plan = planService.getActivePlan(planId);
        Subscription subscription = subscriptionService.createPendingSubscription(user, plan);
        String providerRef = paymentGateway.createPaymentReference(user.getEmail(), plan.getPriceCents(),
                DEFAULT_CURRENCY);
        Payment payment = new Payment(user, subscription, plan.getPriceCents(), PaymentStatus.PENDING, providerRef,
                clock.instant(), null);
        return payments.save(payment);
    }

    @Transactional
    public Payment confirmPayment(long paymentId, String userEmail) {
        Payment existing = requireOwnedPayment(paymentId, userEmail);
        long subscriptionId = existing.getSubscription().getId();
        if (payments.markSucceededIfPending(paymentId) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a pending payment can be confirmed");
        }
        subscriptionService.activate(subscriptionId);
        return requirePayment(paymentId);
    }

    @Transactional
    public Payment failPayment(long paymentId, String userEmail) {
        Payment existing = requireOwnedPayment(paymentId, userEmail);
        long subscriptionId = existing.getSubscription().getId();
        if (payments.markFailedIfPending(paymentId) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a pending payment can be marked failed");
        }
        subscriptionService.markPastDue(subscriptionId);
        return requirePayment(paymentId);
    }

    @Transactional(readOnly = true)
    public List<Payment> findForUser(String userEmail) {
        User user = userService.getByEmail(userEmail);
        return payments.findByUserIdOrderByCreatedAtDescIdDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public Page<Payment> find(String search, PaymentStatus status, Instant start, Instant end, Pageable pageable) {
        return payments.findAll(AccountSpecifications.paymentsMatching(search, status, start, end), pageable);
    }

    /**
     * Streams every matching payment oldest first using keyset batches so exports never load the whole table into
     * memory.
     */
    @Transactional(readOnly = true)
    public void forEach(String search, PaymentStatus status, Instant start, Instant end, Consumer<Payment> action) {
        Specification<Payment> base = AccountSpecifications.paymentsMatching(search, status, start, end);
        Instant lastCreatedAt = null;
        long lastId = 0;

        while (true) {
            Specification<Payment> batchSpec = lastCreatedAt == null
                    ? base
                    : base.and(AccountSpecifications.paymentsAfter(lastCreatedAt, lastId));
            Page<Payment> batch = payments.findAll(batchSpec, PageRequest.of(0, EXPORT_BATCH_SIZE, OLDEST_FIRST));
            if (batch.isEmpty()) {
                return;
            }
            for (Payment payment : batch.getContent()) {
                action.accept(payment);
                lastCreatedAt = payment.getCreatedAt();
                lastId = payment.getId();
            }
            if (batch.getNumberOfElements() < EXPORT_BATCH_SIZE) {
                return;
            }
        }
    }

    @Transactional(readOnly = true)
    public Optional<Payment> findById(long id) {
        return payments.findWithUserAndSubscriptionById(id);
    }

    @Transactional(readOnly = true)
    public long sumReceivedCents(Instant start, Instant end) {
        return payments.sumReceivedCents(clampMin(start), clampMax(end));
    }

    @Transactional(readOnly = true)
    public long sumRefundedCents(Instant start, Instant end) {
        return payments.sumRefundedCents(clampMin(start), clampMax(end));
    }

    /**
     * Atomically marks a SUCCEEDED payment as REFUNDED and notifies the payment gateway inside the same transaction.
     * If the gateway throws, the database change (and any caller audit record in the same transaction) rolls back.
     *
     * @return false if the payment does not exist or could not be refunded any more
     */
    @Transactional
    public boolean refund(long paymentId) {
        if (payments.markRefundedIfSucceeded(paymentId, clock.instant()) != 1) {
            return false;
        }
        Payment payment = requirePayment(paymentId);
        paymentGateway.refund(payment.getProviderRef(), payment.getAmountCents());
        return true;
    }

    private Payment requireOwnedPayment(long paymentId, String userEmail) {
        Payment payment = requirePayment(paymentId);
        String normalizedEmail = User.normalizeEmail(userEmail);
        if (!payment.getUser().getEmail().equals(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
        }
        return payment;
    }

    private Payment requirePayment(long paymentId) {
        return payments.findWithUserAndSubscriptionById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    private static Instant clampMin(Instant instant) {
        return instant == null || instant.isBefore(PG_MIN_INSTANT) ? PG_MIN_INSTANT : instant;
    }

    private static Instant clampMax(Instant instant) {
        return instant == null || instant.isAfter(PG_MAX_INSTANT) ? PG_MAX_INSTANT : instant;
    }
}
