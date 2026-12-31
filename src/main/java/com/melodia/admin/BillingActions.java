package com.melodia.admin;

/** What the payment page asks the billing service to do. Billing talks to the payment provider and owns the change. */
public interface BillingActions {

    /**
     * Gives back the full amount of a successful payment. Billing must check and change the status in one step, so two
     * requests at the same moment cannot both refund it.
     *
     * @return false if the payment could not be refunded any more, for example because someone else just did it
     */
    boolean refund(long paymentId);
}
