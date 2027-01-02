package com.melodia.account;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

    @Override
    @EntityGraph(attributePaths = { "user", "subscription" })
    Page<Payment> findAll(Specification<Payment> spec, Pageable pageable);

    @EntityGraph(attributePaths = { "user", "subscription" })
    Optional<Payment> findWithUserAndSubscriptionById(Long id);

    @EntityGraph(attributePaths = { "user", "subscription" })
    Optional<Payment> findByProviderRef(String providerRef);

    @EntityGraph(attributePaths = { "user", "subscription" })
    List<Payment> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    /**
     * Sums received payments (including ones later refunded) created in {@code [start, end)}. Refunds are subtracted
     * separately by {@link #sumRefundedCents(Instant, Instant)}.
     */
    @Query("""
            SELECT COALESCE(SUM(p.amountCents), 0)
            FROM Payment p
            WHERE p.status IN (
                com.melodia.account.PaymentStatus.SUCCEEDED,
                com.melodia.account.PaymentStatus.REFUNDED
            )
              AND p.createdAt >= :start
              AND p.createdAt < :end
            """)
    long sumReceivedCents(@Param("start") Instant start, @Param("end") Instant end);

    /** Sums refunded payments whose {@code refundedAt} timestamp falls in {@code [start, end)}. */
    @Query("""
            SELECT COALESCE(SUM(p.amountCents), 0)
            FROM Payment p
            WHERE p.status = com.melodia.account.PaymentStatus.REFUNDED
              AND p.refundedAt IS NOT NULL
              AND p.refundedAt >= :start
              AND p.refundedAt < :end
            """)
    long sumRefundedCents(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * Atomically marks a SUCCEEDED payment as REFUNDED in a single database update so concurrent refund requests cannot
     * both succeed.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Payment p
            SET p.status = com.melodia.account.PaymentStatus.REFUNDED,
                p.refundedAt = :refundedAt
            WHERE p.id = :id
              AND p.status = com.melodia.account.PaymentStatus.SUCCEEDED
            """)
    int markRefundedIfSucceeded(@Param("id") long id, @Param("refundedAt") Instant refundedAt);

    /** Atomically marks a PENDING payment as SUCCEEDED. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Payment p
            SET p.status = com.melodia.account.PaymentStatus.SUCCEEDED
            WHERE p.id = :id
              AND p.status = com.melodia.account.PaymentStatus.PENDING
            """)
    int markSucceededIfPending(@Param("id") long id);

    /** Atomically marks a PENDING payment as FAILED. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Payment p
            SET p.status = com.melodia.account.PaymentStatus.FAILED
            WHERE p.id = :id
              AND p.status = com.melodia.account.PaymentStatus.PENDING
            """)
    int markFailedIfPending(@Param("id") long id);
}
