package com.melodia.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The paging, search and date rules that the admin lists and reports share. */
final class ListRequests {

    private static final int MAX_PAGE_SIZE = 100;
    private static final LocalDate FIRST_DATE = LocalDate.of(2000, 1, 1);
    private static final LocalDate LAST_DATE = LocalDate.of(2100, 12, 31);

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

    /** An empty search box means "do not search". */
    static String searchText(String search) {
        return search == null || search.isBlank() ? null : search.strip();
    }

    /** Refuses dates in the wrong order and dates too far away to calculate with. Either date may be null. */
    static void checkDates(LocalDate from, LocalDate to) {
        checkYear(from);
        checkYear(to);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The from date must not be after the to date");
        }
    }

    private static void checkYear(LocalDate date) {
        if (date != null && (date.isBefore(FIRST_DATE) || date.isAfter(LAST_DATE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose dates between 2000 and 2100");
        }
    }
}
