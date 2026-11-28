package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.PlanRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoSubscriptionSeederTest {

    @Mock
    private PlanRepository planRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @InjectMocks
    private DemoSubscriptionSeeder seeder;

    @Test
    void seedsDueDemoSubscriptionsUsingAvailablePlans() {
        Plan first = plan(1L, "Netflix");
        Plan second = plan(2L, "Prime Video");
        when(planRepository.findByIsActiveTrue()).thenReturn(List.of(first, second));
        when(subscriptionRepository.findByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE))
                .thenReturn(List.of(new Subscription(1L, plan(3L, "Other"), SubscriptionStatus.ACTIVE,
                        LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(10), true)));

        seeder.run();

        ArgumentCaptor<Subscription> captor = ArgumentCaptor.forClass(Subscription.class);
        verify(subscriptionRepository, times(2)).save(captor.capture());
        List<Subscription> seeded = captor.getAllValues();
        assertThat(seeded).anySatisfy(subscription -> {
            assertThat(subscription.getPlan().getId()).isEqualTo(1L);
            assertThat(subscription.getEndDate()).isBefore(LocalDateTime.now());
            assertThat(subscription.isAutoRenew()).isFalse();
        });
        assertThat(seeded).anySatisfy(subscription -> {
            assertThat(subscription.getPlan().getId()).isEqualTo(2L);
            assertThat(subscription.getEndDate()).isBefore(LocalDateTime.now().plusHours(24));
            assertThat(subscription.isAutoRenew()).isTrue();
        });
    }

    @Test
    void skipsSeedingWhenEligibleDemoSubscriptionsAlreadyExist() {
        Plan first = plan(1L, "Netflix");
        Plan second = plan(2L, "Prime Video");
        when(planRepository.findByIsActiveTrue()).thenReturn(List.of(first, second));
        when(subscriptionRepository.findByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE)).thenReturn(List.of(
                new Subscription(1L, first, SubscriptionStatus.ACTIVE,
                        LocalDateTime.now().minusDays(31), LocalDateTime.now().minusHours(1), false),
                new Subscription(1L, second, SubscriptionStatus.ACTIVE,
                        LocalDateTime.now().minusDays(89), LocalDateTime.now().plusHours(2), true)));

        seeder.run();

        verify(subscriptionRepository, never()).save(any(Subscription.class));
    }

    private Plan plan(Long id, String name) {
        Plan plan = new Plan(name, "desc", "features", BigDecimal.TEN, BillingCycle.MONTHLY, 30);
        plan.setId(id);
        return plan;
    }
}
