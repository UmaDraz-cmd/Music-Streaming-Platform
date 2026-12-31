package com.melodia.admin.dto;

import java.time.YearMonth;

/** Money received and money given back in one month. Net can be below zero if more was refunded than received. */
public record MonthlyRevenue(YearMonth month, long receivedCents, long refundedCents, long netCents) {
}
