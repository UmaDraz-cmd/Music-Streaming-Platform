package com.melodia.admin;

import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.melodia.admin.dto.PaymentFilter;
import com.melodia.admin.dto.PaymentView;

/** What the payment page reads from the account module, which owns the payments. Nothing here changes a payment. */
public interface PaymentRecords {

    /** Search looks in the user's email and the provider reference, ignoring upper and lower case. */
    Page<PaymentView> find(PaymentFilter filter, Pageable pageable);

    /**
     * Gives every matching payment to the action, one at a time, oldest first. For exports: it must read the rows from
     * the database in small groups and never load them all.
     */
    void forEach(PaymentFilter filter, Consumer<PaymentView> action);

    Optional<PaymentView> findById(long id);

    /**
     * Money received from start up to, but not including, end. Payments that were refunded later still count here,
     * because the refund is subtracted separately.
     */
    long sumReceivedCents(Instant start, Instant end);

    /** Money given back from start up to, but not including, end, by the date of the refund. */
    long sumRefundedCents(Instant start, Instant end);
}
