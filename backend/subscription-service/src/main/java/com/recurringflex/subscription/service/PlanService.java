package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.repository.PlanRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlanService {

    private final PlanRepository planRepository;

    public PlanService(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    public List<Plan> getAllPlans(boolean all) {
        return all ? planRepository.findAll() : planRepository.findByIsActiveTrue();
    }

    public Plan getPlanById(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Plan not found with id: " + id));
    }

    public Plan createPlan(Plan plan) {
        if (plan.getBillingCycle() != null && plan.getDurationDays() == 0) {
            plan.setDurationDays(plan.getBillingCycle().getDays());
        }
        return planRepository.save(plan);
    }

    public Plan updatePlan(Long id, Plan plan) {
        Plan existing = getPlanById(id);
        existing.setName(plan.getName());
        existing.setDescription(plan.getDescription());
        existing.setFeatures(plan.getFeatures());
        existing.setPrice(plan.getPrice());
        existing.setBillingCycle(plan.getBillingCycle());
        existing.setDurationDays(plan.getDurationDays());
        existing.setActive(plan.isActive());
        return planRepository.save(existing);
    }

    public void deactivatePlan(Long id) {
        Plan existing = getPlanById(id);
        existing.setActive(false);
        planRepository.save(existing);
    }
}