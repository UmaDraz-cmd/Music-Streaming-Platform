package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.melodia.common.config.SecurityConfig;
import com.melodia.common.config.TimeConfig;

@WebMvcTest(UserManagementController.class)
@Import({ SecurityConfig.class, TimeConfig.class, UserManagementService.class, SampleUserDirectory.class })
@WithMockUser(username = "boss@example.com", roles = "ADMIN")
class UserManagementApiTests {

    private static final String USERS = "/admin/api/users";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuditLogRepository auditLog;

    @Test
    void listIsPagedAndNewestFirst() throws Exception {
        mvc.perform(get(USERS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.items[*].id", containsInRelativeOrder(46, 45, 27)))
                .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist());
    }

    @Test
    void listCanBeSearchedFilteredAndSorted() throws Exception {
        mvc.perform(get(USERS + "?search=AYESHA&sort=email,asc&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.items[0].email").value("ayesha.khan.16@example.com"));
        mvc.perform(get(USERS + "?role=ROLE_ADMIN"))
                .andExpect(jsonPath("$.items[*].role", everyItem(is("ROLE_ADMIN"))))
                .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get(USERS + "?enabled=false&search=40"))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void exportHoldsEveryMatchingUser() throws Exception {
        String csv = mvc.perform(get(USERS + "/export"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment; filename=\"users-")))
                .andReturn().getResponse().getContentAsString();
        assertThat(csv.lines()).hasSizeGreaterThan(40); // more than one page; another test deletes a user
        assertThat(csv).startsWith("\uFEFF\"User ID\",\"Email\"").doesNotContainIgnoringCase("password");

        String admins = mvc.perform(get(USERS + "/export?role=ROLE_ADMIN&search=bilal"))
                .andReturn().getResponse().getContentAsString();
        assertThat(admins.lines()).hasSize(2);
        assertThat(admins).contains("1,\"bilal.ahmed.1@example.com\",\"Bilal Ahmed 1\",\"ROLE_ADMIN\",\"ACTIVE\",");
    }

    @ParameterizedTest
    @ValueSource(strings = { "size=101", "sort=passwordHash", "role=BOSS" })
    void badListRequestsAreRefused(String query) throws Exception {
        mvc.perform(get(USERS + "?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void detailsAreShownAndUnknownUserIsNotFound() throws Exception {
        mvc.perform(get(USERS + "/7")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(7));
        mvc.perform(get(USERS + "/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void roleCanBeChanged() throws Exception {
        mvc.perform(change(8, "{\"role\":\"ROLE_ADMIN\"}").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.enabled").value(true));
        mvc.perform(change(8, "{\"role\":\"ROLE_USER\"}").with(csrf())).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = { "{}", "{\"role\":\"BOSS\"}", "not json" })
    void badChangesAreRefused(String body) throws Exception {
        mvc.perform(change(9, body).with(csrf())).andExpect(status().isBadRequest());
    }

    @Test
    void activeUserCannotBeDeletedButSuspendedUserCan() throws Exception {
        mvc.perform(delete(USERS + "/11").with(csrf())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Suspend the user before deleting"));
        mvc.perform(change(11, "{\"enabled\":false}").with(csrf())).andExpect(status().isOk());
        mvc.perform(delete(USERS + "/11").with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get(USERS + "/11")).andExpect(status().isNotFound());
    }

    @Test
    void changeWithoutCsrfTokenIsForbidden() throws Exception {
        mvc.perform(change(9, "{\"enabled\":false}")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void normalUserIsForbiddenEverywhere() throws Exception {
        mvc.perform(get(USERS)).andExpect(status().isForbidden());
        mvc.perform(get(USERS + "/7")).andExpect(status().isForbidden());
        mvc.perform(get(USERS + "/export")).andExpect(status().isForbidden());
        mvc.perform(change(7, "{\"enabled\":false}").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete(USERS + "/10").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void visitorWithoutLoginIsBlocked() throws Exception {
        mvc.perform(get(USERS)).andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder change(long id,
            String body) {
        return patch(USERS + "/" + id).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
