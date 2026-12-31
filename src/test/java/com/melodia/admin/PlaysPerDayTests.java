package com.melodia.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.melodia.common.config.SecurityConfig;
import com.melodia.common.config.TimeConfig;

@WebMvcTest(DashboardController.class)
@Import({ SecurityConfig.class, TimeConfig.class, DashboardService.class, SampleDashboardStats.class,
        SamplePayments.class, SampleSubscriptions.class })
@WithMockUser(roles = "ADMIN")
class PlaysPerDayTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsOneEntryForEachDay() throws Exception {
        mvc.perform(get("/admin/api/stats/plays?from=2026-12-01&to=2026-12-07"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].day").value("2026-12-01"))
                .andExpect(jsonPath("$[6].day").value("2026-12-07"));
    }

    @Test
    void refusesDatesInTheWrongOrder() throws Exception {
        mvc.perform(get("/admin/api/stats/plays?from=2026-12-07&to=2026-12-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refusesMoreThanOneYear() throws Exception {
        mvc.perform(get("/admin/api/stats/plays?from=2020-01-01&to=2026-12-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "USER")
    void normalUserIsForbidden() throws Exception {
        mvc.perform(get("/admin/api/stats/plays?from=2026-12-01&to=2026-12-07"))
                .andExpect(status().isForbidden());
    }
}
