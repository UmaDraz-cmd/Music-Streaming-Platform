package com.melodia.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.melodia.common.config.SecurityConfig;
import com.melodia.common.config.TimeConfig;

@WebMvcTest(DashboardController.class)
@Import({ SecurityConfig.class, TimeConfig.class, DashboardService.class, SampleDashboardStats.class,
        SampleUserDirectory.class, SamplePayments.class, SampleSubscriptions.class })
class AdminAccessTests {

    private static final String SUMMARY = "/admin/api/stats/summary";

    @Autowired
    private MockMvc mvc;

    @Test
    void visitorWithoutLoginIsBlocked() throws Exception {
        mvc.perform(get(SUMMARY)).andExpect(status().isUnauthorized());
    }

    @Test
    void normalUserIsForbidden() throws Exception {
        mvc.perform(get(SUMMARY).with(user("listener").roles("USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.totalUsers").doesNotExist());
    }

    @Test
    void adminSeesTheSummary() throws Exception {
        mvc.perform(get(SUMMARY).with(user("boss").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").isNumber())
                .andExpect(jsonPath("$.activeSubscribers").value(16));
    }

    @Test
    void libraryAdminAddressesAreAlsoForAdminsOnly() throws Exception {
        mvc.perform(get("/api/admin/albums").with(user("listener").roles("USER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/albums").with(user("boss").roles("ADMIN"))).andExpect(status().isNotFound());
    }
}
