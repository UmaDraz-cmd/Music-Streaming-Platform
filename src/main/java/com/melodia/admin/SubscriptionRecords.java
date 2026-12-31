package com.melodia.admin;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.melodia.admin.dto.PlanName;
import com.melodia.admin.dto.PlanStatusCount;
import com.melodia.admin.dto.SubscriptionFilter;
import com.melodia.admin.dto.SubscriptionView;

/** What the subscription page reads from the account module, which owns plans and subscriptions. */
public interface SubscriptionRecords {

    /** Search looks in the user's email, ignoring upper and lower case. */
    Page<SubscriptionView> find(SubscriptionFilter filter, Pageable pageable);

    Optional<SubscriptionView> findById(long id);

    /** Every plan in display order, also the ones nobody uses. */
    List<PlanName> findPlans();

    /** Subscriptions grouped by plan and status. Groups with no subscriptions may be missing. */
    List<PlanStatusCount> countByPlanAndStatus();
}
