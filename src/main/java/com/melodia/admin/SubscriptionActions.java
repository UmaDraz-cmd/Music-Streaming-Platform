package com.melodia.admin;

/** What the subscription page asks the billing service to do. Billing owns the change. */
public interface SubscriptionActions {

    /**
     * Stops an ACTIVE or PAST_DUE subscription from renewing and makes it CANCELLED. The user keeps it until the
     * renewal date, and no money is given back. Billing must check and change the status in one step.
     *
     * @return false if it could not be cancelled any more, for example because the user just cancelled it
     */
    boolean cancel(long subscriptionId);
}
