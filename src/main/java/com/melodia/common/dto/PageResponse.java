package com.melodia.common.dto;

import java.util.List;

import org.springframework.data.domain.Page;

/** One page of a list, with the numbers a page control needs. The first page is 0. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
