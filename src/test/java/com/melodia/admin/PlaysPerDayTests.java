package com.melodia.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.melodia.common.config.SecurityConfig;
import com.melodia.common.config.TimeConfig;

@WebMvcTest(DashboardController.class)
@Import({ SecurityConfig.class, TimeConfig.class, DashboardService.class, SampleDashboardStats.class,
        SampleUserDirectory.class, SamplePayments.class, SampleSubscriptions.class })
@WithMockUser(roles = "ADMIN")
class PlaysPerDayTests {

    private static final String TOP_TRACKS = "/admin/api/stats/top-tracks?from=2026-12-01&to=2026-12-07";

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
    void refusesDatesTooFarAwayToCalculate() throws Exception {
        mvc.perform(get("/admin/api/stats/plays").param("from", "+999999999-12-30").param("to", "+999999999-12-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose dates between 2000 and 2100"));
    }

    @Test
    void topTracksAreOrderedAndLimited() throws Exception {
        mvc.perform(get(TOP_TRACKS + "&limit=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].trackId").value(1))
                .andExpect(jsonPath("$[0].title").isNotEmpty())
                .andExpect(jsonPath("$[0].plays").isNumber());
        mvc.perform(get(TOP_TRACKS)).andExpect(jsonPath("$.length()").value(10));
    }

    @ParameterizedTest
    @ValueSource(strings = { "&limit=0", "&limit=51", "&limit=ten" })
    void badTopTrackLimitsAreRefused(String query) throws Exception {
        mvc.perform(get(TOP_TRACKS + query)).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "USER")
    void normalUserIsForbidden() throws Exception {
        mvc.perform(get("/admin/api/stats/plays?from=2026-12-01&to=2026-12-07"))
                .andExpect(status().isForbidden());
        mvc.perform(get(TOP_TRACKS)).andExpect(status().isForbidden());
    }
}
