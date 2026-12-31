package com.melodia.admin.dto;

/** Filters for the user list. A null field means "do not filter by this". */
public record UserFilter(String search, UserRole role, Boolean enabled) {
}
