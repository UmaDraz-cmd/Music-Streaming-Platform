package com.melodia.common.dto;

/** The one JSON shape for errors. */
public record ApiError(int status, String message) {
}
