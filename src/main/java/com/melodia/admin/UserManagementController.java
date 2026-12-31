package com.melodia.admin;

import java.io.IOException;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.melodia.admin.dto.UpdateUserRequest;
import com.melodia.admin.dto.UserFilter;
import com.melodia.admin.dto.UserRole;
import com.melodia.admin.dto.UserView;
import com.melodia.common.dto.PageResponse;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/admin/api/users")
public class UserManagementController {

    private static final List<String> SORT_FIELDS = List.of("email", "displayName", "createdAt");

    private final UserManagementService service;
    private final Clock clock;

    public UserManagementController(UserManagementService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @GetMapping
    public PageResponse<UserView> findUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean enabled,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(service.findUsers(new UserFilter(ListRequests.searchText(search), role, enabled),
                ListRequests.checked(pageable, SORT_FIELDS)));
    }

    /** Takes the same filters as the list, but has no pages: the file holds every match. */
    @GetMapping("/export")
    public void exportUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean enabled,
            HttpServletResponse response) throws IOException {
        CsvWriter csv = CsvWriter.download(response, "users-" + LocalDate.now(clock) + ".csv");
        csv.row("User ID", "Email", "Name", "Role", "Status", "Joined at (Pakistan time)");
        service.exportUsers(new UserFilter(ListRequests.searchText(search), role, enabled), user -> csv.row(
                user.id(), user.email(), user.displayName(), user.role(), user.enabled() ? "ACTIVE" : "SUSPENDED",
                CsvWriter.time(user.createdAt(), clock.getZone())));
    }

    @GetMapping("/{id}")
    public UserView getUser(@PathVariable long id) {
        return service.getUser(id);
    }

    @PatchMapping("/{id}")
    public UserView updateUser(@PathVariable long id, @RequestBody UpdateUserRequest request, Principal admin) {
        if (request.role() == null && request.enabled() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send a role, enabled, or both");
        }
        return service.updateUser(id, request, admin.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable long id, Principal admin) {
        service.deleteUser(id, admin.getName());
    }
}
