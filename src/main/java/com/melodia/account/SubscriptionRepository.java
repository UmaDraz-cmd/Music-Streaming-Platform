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

public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long>, JpaSpecificationExecutor<Subscription> {

    @Override
    @EntityGraph(attributePaths = { "user", "plan" })
    Page<Subscription> findAll(Specification<Subscription> spec, Pageable pageable);

    @EntityGraph(attributePaths = { "user", "plan" })
    Optional<Subscription> findWithUserAndPlanById(Long id);

    @EntityGraph(attributePaths = { "user", "plan" })
    List<Subscription> findByUserIdOrderByStartedAtDescIdDesc(Long userId);

    @Query("""
            SELECT new com.melodia.account.PlanStatusRow(s.plan.id, s.status, COUNT(s))
            FROM Subscription s
            GROUP BY s.plan.id, s.status
            """)
    List<PlanStatusRow> countByPlanAndStatus();

    /**
     * Atomically cancels an ACTIVE or PAST_DUE subscription in a single database update so concurrent requests cannot
     * both cancel it.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Subscription s
            SET s.status = com.melodia.account.SubscriptionStatus.CANCELLED
            WHERE s.id = :id
              AND s.status IN (
                  com.melodia.account.SubscriptionStatus.ACTIVE,
                  com.melodia.account.SubscriptionStatus.PAST_DUE
              )
            """)
    int cancelIfActiveOrPastDue(@Param("id") long id);

    /** Transitions CANCELLED subscriptions whose paid period has ended to EXPIRED. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Subscription s
            SET s.status = com.melodia.account.SubscriptionStatus.EXPIRED
            WHERE s.status = com.melodia.account.SubscriptionStatus.CANCELLED
              AND s.renewsAt IS NOT NULL
              AND s.renewsAt <= :now
            """)
    int expireCancelledDue(@Param("now") Instant now);
}
