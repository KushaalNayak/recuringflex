package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.repository.PlanRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Order(1)
public class PlanDataSeeder implements CommandLineRunner {

    private final PlanRepository planRepository;

    public PlanDataSeeder(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @Override
    public void run(String... args) {
        if (planRepository.count() == 0) {
            planRepository.save(new Plan("Basic", "Essential monthly subscription for individuals",
                    "Core features\n1 active subscription\nEmail support\nWeekly reports",
                    new BigDecimal("9.99"), BillingCycle.MONTHLY, 30));
            planRepository.save(new Plan("Pro", "Advanced features with quarterly billing",
                    "Everything in Basic\nMultiple subscription slots\nPriority support\nAnalytics dashboard",
                    new BigDecimal("29.99"), BillingCycle.QUARTERLY, 90));
            planRepository.save(new Plan("Enterprise", "Full platform access billed yearly",
                    "Everything in Pro\nUnlimited team members\nDedicated account manager\nSLA 99.9% uptime\nAPI access",
                    new BigDecimal("199.99"), BillingCycle.YEARLY, 365));
            planRepository.save(new Plan("Student", "Discounted monthly plan for students",
                    "Core features\nStudent verification\n50% off events\nStudy analytics",
                    new BigDecimal("4.99"), BillingCycle.MONTHLY, 30));
            System.out.println("Seeded default subscription plans");
        }
    }
}