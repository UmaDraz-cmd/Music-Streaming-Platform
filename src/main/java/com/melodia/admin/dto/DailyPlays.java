package com.melodia.admin.dto;

import java.time.LocalDate;

/** One point on the plays-per-day chart. */
public record DailyPlays(LocalDate day, long plays) {
}
