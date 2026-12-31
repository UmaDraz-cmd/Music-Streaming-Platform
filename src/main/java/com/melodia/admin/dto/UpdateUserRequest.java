package com.melodia.admin.dto;

/** The changes an admin may ask for. A null field means "leave it as it is". */
public record UpdateUserRequest(UserRole role, Boolean enabled) {
}
