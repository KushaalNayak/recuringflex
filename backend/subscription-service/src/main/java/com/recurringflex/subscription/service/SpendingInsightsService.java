package com.recurringflex.subscription.service;

import com.recurringflex.subscription.client.PaymentClient;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.SpendingInsightsResponse;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class SpendingInsightsService {

    private static final MathContext MATH_CONTEXT = new MathContext(12, RoundingMode.HALF_UP);

    private final SubscriptionRepository subscriptionRepository;
    private final PaymentClient paymentClient;

    public SpendingInsightsService(SubscriptionRepository subscriptionRepository, PaymentClient paymentClient) {
        this.subscriptionRepository = subscriptionRepository;
        this.paymentClient = paymentClient;
    }

    @Transactional(readOnly = true)
    public SpendingInsightsResponse getInsights(Long userId, LocalDate from, LocalDate to) {
        List<Subscription> subscriptions = userId == null
                ? subscriptionRepository.findAll()
                : subscriptionRepository.findByUserId(userId);
        List<Map<String, Object>> payments = userId == null
                ? paymentClient.getAllPayments()
                : paymentClient.getPaymentsByUser(userId);

        Map<Long, Subscription> subscriptionsById = new LinkedHashMap<>();
        subscriptions.forEach(subscription -> subscriptionsById.put(subscription.getId(), subscription));

        Map<YearMonth, BigDecimal> monthlyTotals = new TreeMap<>();
        Map<Integer, BigDecimal> yearlyTotals = new TreeMap<>();
        Map<String, BigDecimal> categoryTotals = new TreeMap<>();
        Map<String, CostAggregate> costs = new LinkedHashMap<>();
        List<Map<String, Object>> successfulPayments = new ArrayList<>();
        BigDecimal totalSpending = BigDecimal.ZERO;

        for (Map<String, Object> payment : payments) {
            if (!"SUCCESS".equalsIgnoreCase(String.valueOf(payment.get("status")))) continue;
            LocalDate paymentDate = paymentDate(payment);
            if (paymentDate == null || paymentDate.isBefore(from) || paymentDate.isAfter(to)) continue;

            BigDecimal amount = amountOf(payment);
            Subscription subscription = subscriptionForPayment(payment, subscriptionsById);
            String category = categoryFor(subscription);
            String key = costKey(payment);

            totalSpending = totalSpending.add(amount);
            monthlyTotals.merge(YearMonth.from(paymentDate), amount, BigDecimal::add);
            yearlyTotals.merge(paymentDate.getYear(), amount, BigDecimal::add);
            categoryTotals.merge(category, amount, BigDecimal::add);

            CostAggregate aggregate = costs.get(key);
            if (aggregate == null) {
                costs.put(key, new CostAggregate(key, nameForPayment(payment, subscription), category, amount));
            } else {
                aggregate.amount = aggregate.amount.add(amount);
            }
            successfulPayments.add(payment);
        }

        List<SpendingInsightsResponse.PeriodAmount> monthlySpending = monthlyTotals.entrySet().stream()
                .map(entry -> new SpendingInsightsResponse.PeriodAmount(entry.getKey().toString(), entry.getValue()))
                .toList();
        List<SpendingInsightsResponse.PeriodAmount> yearlySpending = yearlyTotals.entrySet().stream()
                .map(entry -> new SpendingInsightsResponse.PeriodAmount(String.valueOf(entry.getKey()), entry.getValue()))
                .toList();
        List<SpendingInsightsResponse.TrendPoint> spendingTrend = buildTrend(monthlySpending);
        final BigDecimal grandTotal = totalSpending;
        List<SpendingInsightsResponse.CategoryAmount> categoryBreakdown = categoryTotals.entrySet().stream()
                .map(entry -> new SpendingInsightsResponse.CategoryAmount(
                        entry.getKey(), entry.getValue(), percentage(entry.getValue(), grandTotal)))
                .sorted(Comparator.comparing(SpendingInsightsResponse.CategoryAmount::amount).reversed())
                .toList();
        List<SpendingInsightsResponse.CostBreakdown> subscriptionCosts = costs.values().stream()
                .map(aggregate -> new SpendingInsightsResponse.CostBreakdown(
                        aggregate.id, aggregate.name, aggregate.category, aggregate.amount))
                .sorted(Comparator.comparing(SpendingInsightsResponse.CostBreakdown::amount).reversed())
                .toList();
        SpendingInsightsResponse.NamedAmount mostExpensive = subscriptionCosts.isEmpty()
                ? new SpendingInsightsResponse.NamedAmount("", "No payments in range", "", BigDecimal.ZERO)
                : new SpendingInsightsResponse.NamedAmount(
                        subscriptionCosts.get(0).id(),
                        subscriptionCosts.get(0).name(),
                        subscriptionCosts.get(0).category(),
                        subscriptionCosts.get(0).amount());

        List<SpendingInsightsResponse.Renewal> upcomingRenewals = subscriptions.stream()
                .filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE)
                .filter(Subscription::isAutoRenew)
                .filter(subscription -> subscription.getEndDate() != null)
                .filter(subscription -> !subscription.getEndDate().toLocalDate().isBefore(LocalDate.now()))
                .filter(subscription -> !subscription.getEndDate().toLocalDate().isAfter(LocalDate.now().plusDays(30)))
                .sorted(Comparator.comparing(Subscription::getEndDate))
                .map(subscription -> new SpendingInsightsResponse.Renewal(
                        String.valueOf(subscription.getId()),
                        subscription.getPlan() != null ? subscription.getPlan().getName() : "Subscription",
                        subscription.getEndDate().toLocalDate().toString(),
                        subscription.getPlan() != null ? subscription.getPlan().getPrice() : BigDecimal.ZERO,
                        ChronoUnit.DAYS.between(LocalDate.now(), subscription.getEndDate().toLocalDate())))
                .toList();
        BigDecimal upcomingRenewalTotal = upcomingRenewals.stream()
                .map(SpendingInsightsResponse.Renewal::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<SpendingInsightsResponse.PaymentHistory> paymentHistory = successfulPayments.stream()
                .sorted(Comparator.comparing((Map<String, Object> value) -> String.valueOf(value.get("createdAt"))).reversed())
                .limit(10)
                .map(payment -> new SpendingInsightsResponse.PaymentHistory(
                        String.valueOf(payment.get("id")),
                        paymentDate(payment).toString(),
                        amountOf(payment),
                        nameForPayment(payment, subscriptionForPayment(payment, subscriptionsById)),
                        String.valueOf(payment.get("referenceId"))))
                .toList();

        SpendingInsightsResponse.StatusCounts counts = new SpendingInsightsResponse.StatusCounts(
                subscriptions.stream().filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE).count(),
                subscriptions.stream().filter(subscription -> subscription.getStatus() == SubscriptionStatus.EXPIRED).count(),
                subscriptions.stream().filter(subscription -> subscription.getStatus() == SubscriptionStatus.CANCELLED).count(),
                subscriptions.size());

        LocalDate today = LocalDate.now();
        return new SpendingInsightsResponse(
                from,
                to,
                totalSpending,
                monthlyTotals.getOrDefault(YearMonth.from(today), BigDecimal.ZERO),
                yearlyTotals.getOrDefault(today.getYear(), BigDecimal.ZERO),
                counts,
                mostExpensive,
                upcomingRenewalTotal,
                upcomingRenewals,
                monthlySpending,
                yearlySpending,
                spendingTrend,
                categoryBreakdown,
                subscriptionCosts,
                paymentHistory);
    }

    private List<SpendingInsightsResponse.TrendPoint> buildTrend(List<SpendingInsightsResponse.PeriodAmount> monthlySpending) {
        List<SpendingInsightsResponse.TrendPoint> trend = new ArrayList<>();
        BigDecimal previous = BigDecimal.ZERO;
        for (SpendingInsightsResponse.PeriodAmount point : monthlySpending) {
            BigDecimal change = previous.compareTo(BigDecimal.ZERO) == 0
                    ? (point.amount().compareTo(BigDecimal.ZERO) > 0 ? BigDecimal.valueOf(100) : BigDecimal.ZERO)
                    : point.amount().subtract(previous).multiply(BigDecimal.valueOf(100)).divide(previous, MATH_CONTEXT);
            trend.add(new SpendingInsightsResponse.TrendPoint(point.period(), point.amount(), change));
            previous = point.amount();
        }
        return trend;
    }

    private BigDecimal percentage(BigDecimal amount, BigDecimal total) {
        if (total.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return amount.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }

    private LocalDate paymentDate(Map<String, Object> payment) {
        Object value = payment.get("createdAt");
        if (value == null) return null;
        String text = String.valueOf(value);
        if (text.length() < 10) return null;
        try {
            return LocalDate.parse(text.substring(0, 10));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private BigDecimal amountOf(Map<String, Object> payment) {
        try {
            return new BigDecimal(String.valueOf(payment.get("amount")));
        } catch (RuntimeException e) {
            return BigDecimal.ZERO;
        }
    }

    private Subscription subscriptionForPayment(Map<String, Object> payment, Map<Long, Subscription> subscriptionsById) {
        String reference = String.valueOf(payment.get("referenceId"));
        if (!reference.startsWith("SUB-")) return null;
        try {
            return subscriptionsById.get(Long.valueOf(reference.substring(4)));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String costKey(Map<String, Object> payment) {
        Object reference = payment.get("referenceId");
        if (reference != null && String.valueOf(reference).startsWith("SUB-")) {
            return String.valueOf(reference).substring(4);
        }
        Object description = payment.get("description");
        return description == null || String.valueOf(description).isBlank()
                ? String.valueOf(reference)
                : String.valueOf(description);
    }

    private String nameForPayment(Map<String, Object> payment, Subscription subscription) {
        if (subscription != null && subscription.getPlan() != null) return subscription.getPlan().getName();
        Object description = payment.get("description");
        if (description != null && !String.valueOf(description).isBlank()) return String.valueOf(description);
        return "Other payment";
    }

    private String categoryFor(Subscription subscription) {
        if (subscription == null || subscription.getPlan() == null || subscription.getPlan().getBillingCycle() == null) {
            return "Other";
        }
        Plan plan = subscription.getPlan();
        String category = plan.getBillingCycle().name().toLowerCase();
        return category.substring(0, 1).toUpperCase() + category.substring(1);
    }

    private static class CostAggregate {
        private final String id;
        private final String name;
        private final String category;
        private BigDecimal amount;

        private CostAggregate(String id, String name, String category, BigDecimal amount) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.amount = amount;
        }
    }
}
