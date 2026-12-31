package com.melodia.admin.dto;

import java.time.Instant;

/** Filters for the payment list. A null field means "do not filter by this". The start is included, the end is not. */
public record PaymentFilter(String search, PaymentStatus status, Instant start, Instant end) {
}
