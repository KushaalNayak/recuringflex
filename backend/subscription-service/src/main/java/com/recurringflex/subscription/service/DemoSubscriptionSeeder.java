package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.PlanRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed-demo-subscriptions", havingValue = "true")
public class DemoSubscriptionSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSubscriptionSeeder.class);

    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;

    public DemoSubscriptionSeeder(PlanRepository planRepository, SubscriptionRepository subscriptionRepository) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Override
    public void run(String... args) {
        List<Plan> plans = planRepository.findByIsActiveTrue();
        if (plans.isEmpty()) {
            plans = planRepository.findAll();
        }
        if (plans.isEmpty()) {
            return;
        }

        Plan expiringPlan = plans.get(0);
        Plan renewingPlan = plans.size() > 1 ? plans.get(1) : expiringPlan;
        LocalDateTime now = LocalDateTime.now();
        List<Subscription> active = subscriptionRepository.findByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE);
        boolean hasExpiring = active.stream().anyMatch(subscription -> isPlan(subscription, expiringPlan.getId())
                && !subscription.isAutoRenew()
                && subscription.getEndDate() != null && subscription.getEndDate().isBefore(now));
        boolean hasRenewing = active.stream().anyMatch(subscription -> isPlan(subscription, renewingPlan.getId())
                && subscription.isAutoRenew()
                && subscription.getEndDate() != null
                && !subscription.getEndDate().isAfter(now.plusHours(24)));

        int seeded = 0;
        if (!hasExpiring) {
            subscriptionRepository.save(new Subscription(1L, expiringPlan, SubscriptionStatus.ACTIVE,
                    now.minusDays(31), now.minusHours(1), false));
            seeded++;
        }
        if (!hasRenewing) {
            subscriptionRepository.save(new Subscription(1L, renewingPlan, SubscriptionStatus.ACTIVE,
                    now.minusDays(89), now.plusHours(2), true));
            seeded++;
        }
        if (seeded > 0) {
            log.info("Seeded {} demo subscription(s) for lifecycle checks", seeded);
        }
    }

    private boolean isPlan(Subscription subscription, Long planId) {
        return subscription.getPlan() != null && planId != null && planId.equals(subscription.getPlan().getId());
    }
}
