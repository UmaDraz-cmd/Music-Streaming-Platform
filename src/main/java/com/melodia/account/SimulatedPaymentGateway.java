package com.melodia.account;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Local development payment gateway that generates synthetic provider references and accepts refunds without contacting
 * an external bank. Replace or override with {@code @Primary} when integrating a live {@link PaymentGateway}.
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    @Override
    public String createPaymentReference(String userEmail, long amountCents, String currency) {
        return "sim_pay_" + UUID.randomUUID().toString().replace("-", "");
    }

    @Override
    public void refund(String providerRef, long amountCents) {
        // No external network call in local simulation.
    }
}
