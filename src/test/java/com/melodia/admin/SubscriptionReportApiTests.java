package com.melodia.admin;

import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.melodia.common.config.SecurityConfig;
import com.melodia.common.config.TimeConfig;

@WebMvcTest(SubscriptionReportController.class)
@Import({ SecurityConfig.class, TimeConfig.class, SubscriptionReportService.class, SampleSubscriptions.class })
@WithMockUser(username = "boss@example.com", roles = "ADMIN")
class SubscriptionReportApiTests {

    private static final String SUBSCRIPTIONS = "/admin/api/subscriptions";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuditLogRepository auditLog;

    @Test
    void listIsPagedAndNewestFirst() throws Exception {
        mvc.perform(get(SUBSCRIPTIONS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.totalItems").value(40))
                .andExpect(jsonPath("$.items[*].id", containsInRelativeOrder(40, 39, 25)))
                .andExpect(jsonPath("$.items[0].renewsAt").isNotEmpty());
    }

    @Test
    void listCanBeFilteredSearchedAndSorted() throws Exception {
        mvc.perform(get(SUBSCRIPTIONS + "?status=EXPIRED&planId=2&sort=renewsAt,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].status", everyItem(is("EXPIRED"))))
                .andExpect(jsonPath("$.items[*].planName", everyItem(is("Family"))))
                .andExpect(jsonPath("$.items[*].id", containsInRelativeOrder(24, 28, 32, 36)));
        mvc.perform(get(SUBSCRIPTIONS + "?search=BILAL.AHMED.1@"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(1));
        mvc.perform(get(SUBSCRIPTIONS + "?sort=renewsAt,asc&size=1&page=39"))
                .andExpect(jsonPath("$.items[0].status").value("PENDING"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "size=101", "sort=planName", "status=PAUSED", "planId=premium" })
    void badListRequestsAreRefused(String query) throws Exception {
        mvc.perform(get(SUBSCRIPTIONS + "?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void plansShowTheirNumbersForEachStatus() throws Exception {
        mvc.perform(get(SUBSCRIPTIONS + "/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].planName").value("Premium"))
                .andExpect(jsonPath("$[0].countByStatus.PENDING").value(1))
                .andExpect(jsonPath("$[1].planName").value("Family"))
                .andExpect(jsonPath("$[1].countByStatus.PENDING").value(0));
    }

    @Test
    void subscriptionCanBeCancelledOnlyOnce() throws Exception {
        mvc.perform(post(SUBSCRIPTIONS + "/3/cancel").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post(SUBSCRIPTIONS + "/3/cancel").with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Only an active or past due subscription can be cancelled"));
        mvc.perform(post(SUBSCRIPTIONS + "/999/cancel").with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void cancelWithoutCsrfTokenIsForbidden() throws Exception {
        mvc.perform(post(SUBSCRIPTIONS + "/5/cancel")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void normalUserIsForbiddenEverywhere() throws Exception {
        mvc.perform(get(SUBSCRIPTIONS)).andExpect(status().isForbidden());
        mvc.perform(get(SUBSCRIPTIONS + "/plans")).andExpect(status().isForbidden());
        mvc.perform(post(SUBSCRIPTIONS + "/5/cancel").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void visitorWithoutLoginIsBlocked() throws Exception {
        mvc.perform(get(SUBSCRIPTIONS)).andExpect(status().isUnauthorized());
    }
}
