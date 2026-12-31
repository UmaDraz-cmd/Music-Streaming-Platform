package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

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

@WebMvcTest(PaymentReportController.class)
@Import({ SecurityConfig.class, TimeConfig.class, PaymentReportService.class, SamplePayments.class })
@WithMockUser(username = "boss@example.com", roles = "ADMIN")
class PaymentReportApiTests {

    private static final String PAYMENTS = "/admin/api/payments";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Clock clock;

    @MockitoBean
    private AuditLogRepository auditLog;

    @Test
    void listIsPagedAndNewestFirst() throws Exception {
        mvc.perform(get(PAYMENTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.totalItems").value(60))
                .andExpect(jsonPath("$.items[*].id", containsInRelativeOrder(60, 59, 45)));
    }

    @Test
    void listCanBeFilteredSearchedAndSorted() throws Exception {
        mvc.perform(get(PAYMENTS + "?status=FAILED&sort=amountCents,desc&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(6))
                .andExpect(jsonPath("$.items[*].status", everyItem(is("FAILED"))))
                .andExpect(jsonPath("$.items[0].amountCents").value(149900));
        mvc.perform(get(PAYMENTS + "?search=BILAL.AHMED.1@"))
                .andExpect(jsonPath("$.items[*].id", is(List.of(41, 1))));
        mvc.perform(get(PAYMENTS + "?to=" + LocalDate.now(clock).minusYears(1)))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = { "?size=101", "?sort=providerRef", "?status=PAID", "?from=2026-12-07&to=2026-12-01",
            "?from=yesterday", "?to=2101-01-01", "/export?status=PAID", "/export?from=2026-12-07&to=2026-12-01", "/revenue?months=0", "/revenue?months=13" })
    void badRequestsAreRefused(String query) throws Exception {
        mvc.perform(get(PAYMENTS + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void exportHoldsEveryMatchingPayment() throws Exception {
        String csv = mvc.perform(get(PAYMENTS + "/export"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment; filename=\"payments-")))
                .andReturn().getResponse().getContentAsString();
        assertThat(csv.lines()).hasSize(61);
        assertThat(csv).startsWith("\uFEFF\"Payment ID\",\"User ID\"");

        String failed = mvc.perform(get(PAYMENTS + "/export?status=FAILED"))
                .andReturn().getResponse().getContentAsString();
        assertThat(failed.lines().skip(1)).hasSize(6).allMatch(line -> line.contains(",\"FAILED\","));
    }

    @Test
    void revenueHasOneEntryForEachMonth() throws Exception {
        mvc.perform(get(PAYMENTS + "/revenue?months=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].month").value(YearMonth.now(clock).toString()))
                .andExpect(jsonPath("$[1].netCents").isNumber());
    }

    @Test
    void paymentCanBeRefundedOnlyOnce() throws Exception {
        mvc.perform(post(PAYMENTS + "/21/refund").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"))
                .andExpect(jsonPath("$.refundedAt").isNotEmpty());
        mvc.perform(post(PAYMENTS + "/21/refund").with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This payment was already refunded"));
    }

    @Test
    void failedOrUnknownPaymentCannotBeRefunded() throws Exception {
        mvc.perform(post(PAYMENTS + "/20/refund").with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Only a successful payment can be refunded"));
        mvc.perform(post(PAYMENTS + "/999/refund").with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void refundWithoutCsrfTokenIsForbidden() throws Exception {
        mvc.perform(post(PAYMENTS + "/23/refund")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void normalUserIsForbiddenEverywhere() throws Exception {
        mvc.perform(get(PAYMENTS)).andExpect(status().isForbidden());
        mvc.perform(get(PAYMENTS + "/revenue")).andExpect(status().isForbidden());
        mvc.perform(get(PAYMENTS + "/export")).andExpect(status().isForbidden());
        mvc.perform(post(PAYMENTS + "/23/refund").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void visitorWithoutLoginIsBlocked() throws Exception {
        mvc.perform(get(PAYMENTS)).andExpect(status().isUnauthorized());
    }
}
