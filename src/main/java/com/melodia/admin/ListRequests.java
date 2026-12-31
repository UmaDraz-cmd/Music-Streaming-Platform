package com.melodia.admin;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The paging rules that every admin list shares. */
final class ListRequests {

    private static final int MAX_PAGE_SIZE = 100;

    private ListRequests() {
    }

    /** Refuses huge pages and unknown sort fields. Sorting by id last keeps equal rows in a steady order. */
    static Pageable checked(Pageable pageable, List<String> sortFields) {
        if (pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a page size of 100 or less");
        }
        for (Sort.Order order : pageable.getSort()) {
            if (!sortFields.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Sort by one of: " + String.join(", ", sortFields));
            }
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                pageable.getSort().and(Sort.by("id")));
    }
}
