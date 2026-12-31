package com.melodia.admin;

import java.security.Principal;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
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

@RestController
@RequestMapping("/admin/api/users")
public class UserManagementController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORT_FIELDS = Set.of("email", "displayName", "createdAt");

    private final UserManagementService service;

    public UserManagementController(UserManagementService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<UserView> findUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean enabled,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        String text = search == null || search.isBlank() ? null : search.strip();
        return PageResponse.from(service.findUsers(new UserFilter(text, role, enabled), checked(pageable)));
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

    /** Refuses huge pages and unknown sort fields. Sorting by id last keeps equal rows in a steady order. */
    private static Pageable checked(Pageable pageable) {
        if (pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a page size of 100 or less");
        }
        for (Sort.Order order : pageable.getSort()) {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort by email, displayName or createdAt");
            }
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                pageable.getSort().and(Sort.by("id")));
    }
}
