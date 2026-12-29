package com.uco.eoi.borrower;

import java.util.List;

/**
 * Everything the dashboard screen needs, in one object.
 * Counts are computed once on the server so the view does no arithmetic.
 */
public record DashboardView(
        String quarter,
        String quarterLabel,
        String dueDateText,
        long daysLeft,
        List<BorrowerRow> rows,
        List<NotStarted> notStarted,
        int total,
        int dueCount,
        int draftCount,
        int submittedCount,
        int approvedCount,
        int returnedCount,
        int overdueCount) {

    /** Reports still to be approved, the ones the deadline is about. */
    public int approvedPercent() {
        return total == 0 ? 0 : approvedCount * 100 / total;
    }

    public int pendingCount() {
        return total - approvedCount;
    }
}
