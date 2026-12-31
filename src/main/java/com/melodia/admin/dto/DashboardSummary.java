package com.melodia.admin.dto;

/** The five numbers shown at the top of the admin dashboard. */
public record DashboardSummary(
		long totalUsers,
		long activeSubscribers,
		long monthlyRevenueCents,
		long tracksInLibrary,
		long recentSignups) {
}
