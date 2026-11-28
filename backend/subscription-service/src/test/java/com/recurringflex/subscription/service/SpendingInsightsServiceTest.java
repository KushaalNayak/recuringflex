package com.recurringflex.subscription.service;

import com.recurringflex.subscription.client.PaymentClient;
import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.SpendingInsightsResponse;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpendingInsightsServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private PaymentClient paymentClient;

    @InjectMocks
    private SpendingInsightsService service;

    @Test
    void userInsightsUseSuccessfulPaymentsAndSubscriptionCategories() {
        Subscription subscription = subscription();
        when(subscriptionRepository.findByUserId(42L)).thenReturn(List.of(subscription));
        when(paymentClient.getPaymentsByUser(42L)).thenReturn(List.of(
                payment(1L, "9.99", "2026-11-02T10:00:00", "SUB-7", "SUCCESS"),
                payment(2L, "20.50", "2026-11-15T10:00:00", "SUB-7", "SUCCESS"),
                payment(3L, "99.00", "2026-11-16T10:00:00", "SUB-7", "FAILED")));

        SpendingInsightsResponse result = service.getInsights(
                42L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertThat(result.totalSpending()).isEqualByComparingTo("30.49");
        assertThat(result.monthlySpending()).hasSize(1);
        assertThat(result.monthlySpending().get(0).amount()).isEqualByComparingTo("30.49");
        assertThat(result.yearlySpending().get(0).amount()).isEqualByComparingTo("30.49");
        assertThat(result.categoryBreakdown()).extracting(SpendingInsightsResponse.CategoryAmount::category)
                .containsExactly("Monthly");
        assertThat(result.mostExpensiveSubscription().name()).isEqualTo("Pro");
        assertThat(result.mostExpensiveSubscription().amount()).isEqualByComparingTo("30.49");
        assertThat(result.statusCounts().active()).isEqualTo(1);
        assertThat(result.upcomingRenewals()).hasSize(1);
        assertThat(result.upcomingRenewalTotal()).isEqualByComparingTo("9.99");
        assertThat(result.paymentHistory()).hasSize(2);
    }

    @Test
    void adminInsightsUseAllPaymentsWhenNoUserIsProvided() {
        when(subscriptionRepository.findAll()).thenReturn(List.of(subscription()));
        when(paymentClient.getAllPayments()).thenReturn(List.of(
                payment(9L, "15.00", "2026-11-10T10:00:00", "SUB-7", "SUCCESS")));

        SpendingInsightsResponse result = service.getInsights(
                null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertThat(result.totalSpending()).isEqualByComparingTo("15.00");
        assertThat(result.paymentHistory()).hasSize(1);
        assertThat(result.subscriptionCosts()).hasSize(1);
    }

    private Subscription subscription() {
        Plan plan = new Plan("Pro", "desc", "features", new BigDecimal("9.99"), BillingCycle.MONTHLY, 30);
        plan.setId(3L);
        LocalDateTime end = LocalDateTime.now().plusDays(10);
        Subscription subscription = new Subscription(42L, plan, SubscriptionStatus.ACTIVE,
                end.minusDays(30), end, true);
        subscription.setId(7L);
        return subscription;
    }

    private Map<String, Object> payment(Long id, String amount, String createdAt,
                                        String referenceId, String status) {
        return Map.of(
                "id", id,
                "amount", amount,
                "createdAt", createdAt,
                "referenceId", referenceId,
                "description", "Subscription payment",
                "status", status);
    }
}
