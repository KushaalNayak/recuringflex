package com.recurringflex.subscription.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SpendingInsightsResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal totalSpending,
        BigDecimal currentMonthSpending,
        BigDecimal currentYearSpending,
        StatusCounts statusCounts,
        NamedAmount mostExpensiveSubscription,
        BigDecimal upcomingRenewalTotal,
        List<Renewal> upcomingRenewals,
        List<PeriodAmount> monthlySpending,
        List<PeriodAmount> yearlySpending,
        List<TrendPoint> spendingTrend,
        List<CategoryAmount> categoryBreakdown,
        List<CostBreakdown> subscriptionCosts,
        List<PaymentHistory> paymentHistory) {

    public record PeriodAmount(String period, BigDecimal amount) {}

    public record StatusCounts(long active, long expired, long cancelled, long total) {}

    public record NamedAmount(String id, String name, String category, BigDecimal amount) {}

    public record Renewal(String id, String name, String renewalDate, BigDecimal amount, long daysUntil) {}

    public record PaymentHistory(String id, String date, BigDecimal amount, String subscriptionName, String referenceId) {}

    public record TrendPoint(String period, BigDecimal amount, BigDecimal changePercentage) {}

    public record CategoryAmount(String category, BigDecimal amount, BigDecimal percentage) {}

    public record CostBreakdown(String id, String name, String category, BigDecimal amount) {}
}
