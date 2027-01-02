package com.melodia.account;

import java.security.Principal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.melodia.account.dto.PlanResponse;
import com.melodia.account.dto.SubscriptionResponse;

/** Plan browsing and self-service subscription management endpoints. */
@RestController
@RequestMapping("/api")
public class SubscriptionController {

    private final PlanService plans;
    private final UserService users;
    private final SubscriptionService subscriptions;

    public SubscriptionController(PlanService plans, UserService users, SubscriptionService subscriptions) {
        this.plans = plans;
        this.users = users;
        this.subscriptions = subscriptions;
    }

    @GetMapping("/plans")
    public List<PlanResponse> listPlans() {
        return plans.findActivePlans().stream().map(PlanResponse::from).toList();
    }

    @GetMapping("/subscriptions")
    public List<SubscriptionResponse> mySubscriptions(Principal principal) {
        User user = users.getByEmail(principal.getName());
        return subscriptions.findForUser(user).stream().map(SubscriptionResponse::from).toList();
    }

    @PostMapping("/subscriptions/{id}/cancel")
    public SubscriptionResponse cancel(@PathVariable long id, Principal principal) {
        return SubscriptionResponse.from(subscriptions.cancelForUser(id, principal.getName()));
    }
}
