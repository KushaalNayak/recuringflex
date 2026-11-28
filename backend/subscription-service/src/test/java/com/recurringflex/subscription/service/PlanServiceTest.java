package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.repository.PlanRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest {

    @Mock
    private PlanRepository planRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @InjectMocks
    private PlanService service;

    @Test
    void getAllPlansFiltersInactivePlansUnlessAllRequested() {
        Plan active = plan("Basic", BigDecimal.TEN, BillingCycle.MONTHLY, 30);
        when(planRepository.findByIsActiveTrue()).thenReturn(List.of(active));
        when(planRepository.findAll()).thenReturn(List.of(active));

        assertThat(service.getAllPlans(false)).containsExactly(active);
        assertThat(service.getAllPlans(true)).containsExactly(active);
        verify(planRepository).findByIsActiveTrue();
        verify(planRepository).findAll();
    }

    @Test
    void getPlanByIdThrowsWhenMissing() {
        when(planRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPlanById(99L))
                .hasMessage("Plan not found with id: 99");
    }

    @Test
    void createPlanDerivesDurationFromBillingCycle() {
        Plan plan = plan("Quarterly", BigDecimal.valueOf(29.99), BillingCycle.QUARTERLY, 0);
        when(planRepository.save(any(Plan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Plan saved = service.createPlan(plan);

        assertThat(saved.getDurationDays()).isEqualTo(90);
        assertThat(BillingCycle.MONTHLY.getDays()).isEqualTo(30);
        assertThat(BillingCycle.YEARLY.getDays()).isEqualTo(365);
    }

    @Test
    void createPlanKeepsExplicitDuration() {
        Plan plan = plan("Custom", BigDecimal.ONE, BillingCycle.MONTHLY, 45);
        when(planRepository.save(any(Plan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.createPlan(plan).getDurationDays()).isEqualTo(45);
    }

    @Test
    void updatePlanCopiesAllEditableFields() {
        Plan existing = plan("Old", BigDecimal.ONE, BillingCycle.MONTHLY, 30);
        existing.setId(1L);
        Plan update = plan("New", BigDecimal.TEN, BillingCycle.YEARLY, 365);
        update.setDescription("new description");
        update.setFeatures("new features");
        update.setActive(false);
        when(planRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(planRepository.save(any(Plan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Plan saved = service.updatePlan(1L, update);

        assertThat(saved.getName()).isEqualTo("New");
        assertThat(saved.getDescription()).isEqualTo("new description");
        assertThat(saved.getFeatures()).isEqualTo("new features");
        assertThat(saved.getPrice()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(saved.getBillingCycle()).isEqualTo(BillingCycle.YEARLY);
        assertThat(saved.getDurationDays()).isEqualTo(365);
        assertThat(saved.isActive()).isFalse();
    }

    @Test
    void deactivatePlanMarksPlanInactive() {
        Plan existing = plan("Basic", BigDecimal.TEN, BillingCycle.MONTHLY, 30);
        when(planRepository.findById(1L)).thenReturn(Optional.of(existing));

        service.deactivatePlan(1L);

        assertThat(existing.isActive()).isFalse();
        verify(planRepository).save(existing);
    }

    @Test
    void deletePlanRemovesPlanWithoutSubscriptions() {
        Plan existing = plan("Basic", BigDecimal.TEN, BillingCycle.MONTHLY, 30);
        when(planRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(subscriptionRepository.existsByPlanId(1L)).thenReturn(false);

        service.deletePlan(1L);

        verify(planRepository).deleteById(1L);
    }

    @Test
    void deletePlanRejectsPlanWithSubscriptions() {
        Plan existing = plan("Basic", BigDecimal.TEN, BillingCycle.MONTHLY, 30);
        when(planRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(subscriptionRepository.existsByPlanId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.deletePlan(1L))
                .hasMessageContaining("existing subscriptions");

        verify(planRepository, never()).deleteById(1L);
    }

    private Plan plan(String name, BigDecimal price, BillingCycle cycle, int durationDays) {
        return new Plan(name, "desc", "features", price, cycle, durationDays);
    }
}
