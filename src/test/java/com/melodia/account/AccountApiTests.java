package com.melodia.account;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.melodia.common.config.SecurityConfig;
import com.melodia.common.config.TimeConfig;

@WebMvcTest({ AuthController.class, AccountController.class, SubscriptionController.class, PaymentController.class })
@Import({ SecurityConfig.class, TimeConfig.class, AccountErrorHandler.class })
@WithMockUser(username = "ayesha@example.com", roles = "USER")
class AccountApiTests {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PlanService planService;

    @MockitoBean
    private SubscriptionService subscriptionService;

    @MockitoBean
    private BillingService billingService;

    @Test
    void registerReturnsCreatedProfileWithoutPasswordHash() throws Exception {
        User created = sampleUser(1L, "ayesha@example.com", "Ayesha");
        when(userService.register(eq("ayesha@example.com"), eq("Ayesha"), eq("StrongPass1!"))).thenReturn(created);

        mvc.perform(post("/api/auth/register").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ayesha@example.com\",\"displayName\":\"Ayesha\",\"password\":\"StrongPass1!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ayesha@example.com"))
                .andExpect(jsonPath("$.role").value("ROLE_USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void invalidRegisterPayloadReturnsApiError() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"not-an-email\",\"displayName\":\"\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void profileReadUpdateAndCsrfProtectionWork() throws Exception {
        User user = sampleUser(1L, "ayesha@example.com", "Ayesha");
        User updated = sampleUser(1L, "ayesha@example.com", "Ayesha K.");
        when(userService.getByEmail("ayesha@example.com")).thenReturn(user);
        when(userService.updateDisplayName("ayesha@example.com", "Ayesha K.")).thenReturn(updated);

        mvc.perform(get("/api/account/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ayesha"));

        mvc.perform(patch("/api/account/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"displayName\":\"Ayesha K.\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/account/me").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"displayName\":\"Ayesha K.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ayesha K."));
    }

    @Test
    void plansCheckoutAndCancelEndpointsReturnExpectedShapes() throws Exception {
        User user = sampleUser(1L, "ayesha@example.com", "Ayesha");
        Plan premium = new Plan("PREMIUM", "Premium", 99900, 1, true);
        ReflectionTestUtils.setField(premium, "id", 1L);
        Subscription sub = new Subscription(user, premium, SubscriptionStatus.ACTIVE,
                Instant.parse("2027-01-01T00:00:00Z"), Instant.parse("2027-01-31T00:00:00Z"));
        ReflectionTestUtils.setField(sub, "id", 10L);
        Payment payment = new Payment(user, sub, 99900, PaymentStatus.PENDING, "sim_pay_1",
                Instant.parse("2027-01-01T00:00:00Z"), null);
        ReflectionTestUtils.setField(payment, "id", 20L);

        when(planService.findActivePlans()).thenReturn(List.of(premium));
        when(billingService.startCheckout("ayesha@example.com", 1L)).thenReturn(payment);
        when(subscriptionService.cancelForUser(10L, "ayesha@example.com")).thenReturn(sub);

        mvc.perform(get("/api/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].priceCents").value(99900));

        mvc.perform(post("/api/payments/checkout").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"planId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amountCents").value(99900));

        mvc.perform(post("/api/subscriptions/10/cancel").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    private static User sampleUser(long id, String email, String displayName) {
        Role role = new Role(RoleName.ROLE_USER);
        ReflectionTestUtils.setField(role, "id", 1L);
        User user = new User(email, displayName, "{bcrypt}secret", role, true, Instant.parse("2027-01-01T00:00:00Z"));
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
