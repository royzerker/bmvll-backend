package com.bmvll.backend.dto;

import java.util.List;

public record StatsResponse(
        long totalLoans,
        long activeLoans,
        long overdueLoans,
        long returnedOnTime,
        long returnedLate,
        double averageDelayDays,
        List<CountItem> mostLoaned,
        List<CountItem> byCategory,
        List<CountItem> byMemberType,
        long totalBooks,
        long totalCopies,
        long availableCopies,
        long totalMembers) {
}
