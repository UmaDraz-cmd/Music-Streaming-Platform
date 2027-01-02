package com.melodia.account;

/**
 * Abstraction for the external payment provider or banking integration. Implementations return a unique provider
 * reference when creating a payment and throw an exception if a refund fails so the database transaction rolls back.
 */
public interface PaymentGateway {

    String createPaymentReference(String userEmail, long amountCents, String currency);

    void refund(String providerRef, long amountCents);
}
