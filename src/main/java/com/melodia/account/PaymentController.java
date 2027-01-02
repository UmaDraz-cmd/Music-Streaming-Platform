package com.melodia.account;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.melodia.account.dto.CheckoutRequest;
import com.melodia.account.dto.PaymentResponse;

import jakarta.validation.Valid;

/**
 * Checkout and payment history endpoints for the signed-in user.
 *
 * <p>The {@code confirm} and {@code fail} endpoints complete pending payments in local simulation mode; replace them
 * with a signed provider webhook when integrating a live bank or payment processor.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final BillingService billing;

    public PaymentController(BillingService billing) {
        this.billing = billing;
    }

    @GetMapping
    public List<PaymentResponse> myPayments(Principal principal) {
        return billing.findForUser(principal.getName()).stream().map(PaymentResponse::from).toList();
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse checkout(@Valid @RequestBody CheckoutRequest request, Principal principal) {
        return PaymentResponse.from(billing.startCheckout(principal.getName(), request.planId()));
    }

    @PostMapping("/{id}/confirm")
    public PaymentResponse confirm(@PathVariable long id, Principal principal) {
        return PaymentResponse.from(billing.confirmPayment(id, principal.getName()));
    }

    @PostMapping("/{id}/fail")
    public PaymentResponse fail(@PathVariable long id, Principal principal) {
        return PaymentResponse.from(billing.failPayment(id, principal.getName()));
    }
}
