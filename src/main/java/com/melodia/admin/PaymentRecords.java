package com.melodia.admin;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.melodia.admin.dto.PaymentFilter;
import com.melodia.admin.dto.PaymentView;

/** What the payment page reads from the account module, which owns the payments. Nothing here changes a payment. */
public interface PaymentRecords {

    /** Search looks in the user's email and the provider reference, ignoring upper and lower case. */
    Page<PaymentView> find(PaymentFilter filter, Pageable pageable);

    Optional<PaymentView> findById(long id);

    /**
     * Money received from start up to, but not including, end. Payments that were refunded later still count here,
     * because the refund is subtracted separately.
     */
    long sumReceivedCents(Instant start, Instant end);

    /** Money given back from start up to, but not including, end, by the date of the refund. */
    long sumRefundedCents(Instant start, Instant end);
}
