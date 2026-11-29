package com.recurringflex.subscription.service;

import com.recurringflex.subscription.client.PaymentClient;
import com.recurringflex.subscription.client.UserClient;
import com.recurringflex.subscription.model.*;
import com.recurringflex.subscription.repository.PlanRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class SubscriptionService {

    public record LifecycleCheckResult(int reminders, int emails, int renewed, int expired) {
        public LifecycleCheckResult(int reminders, int renewed, int expired) {
            this(reminders, 0, renewed, expired);
        }
    }

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final PaymentClient paymentClient;
    private final UserClient userClient;
    private final NotificationService notificationService;
    private final SubscriptionMailService subscriptionMailService;

    public SubscriptionService(SubscriptionRepository subscriptionRepository,
                               PlanRepository planRepository,
                               PaymentClient paymentClient,
                               UserClient userClient,
                               NotificationService notificationService,
                               SubscriptionMailService subscriptionMailService) {
        this.subscriptionRepository = subscriptionRepository;
        this.planRepository = planRepository;
        this.paymentClient = paymentClient;
        this.userClient = userClient;
        this.notificationService = notificationService;
        this.subscriptionMailService = subscriptionMailService;
    }

    @Transactional
    public Subscription activateSubscription(Long userId, Long planId, boolean autoRenew) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found with id: " + planId));

        if (!plan.isActive()) {
            throw new RuntimeException("Plan is not active");
        }

        Map<String, Object> user = userClient.getUserById(userId);
        if (user == null || user.get("id") == null) {
            throw new RuntimeException("User not found with id: " + userId);
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endDate = now.plusDays(plan.getDurationDays());
        Subscription subscription = new Subscription(userId, plan, SubscriptionStatus.ACTIVE, now, endDate, autoRenew);
        subscription = subscriptionRepository.save(subscription);

        boolean paid = chargeForSubscription(subscription, "Subscription activation");
        if (!paid) {
            notificationService.createForSubscription(subscription, NotificationType.PAYMENT_FAILED,
                    "Payment failed", "Payment for " + plan.getName() + " activation failed or is pending.",
                    LocalDateTime.now());
        }

        return subscription;
    }

    @Transactional
    public Subscription renewSubscription(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found with id: " + subscriptionId));

        if (subscription.getStatus() == SubscriptionStatus.CANCELLED) {
            throw new RuntimeException("Cannot renew a cancelled subscription");
        }

        Plan plan = subscription.getPlan();
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime newStart = subscription.getEndDate().isAfter(now) ? subscription.getEndDate() : now;
        LocalDateTime newEnd = newStart.plusDays(plan.getDurationDays());

        subscription.setStartDate(newStart);
        subscription.setEndDate(newEnd);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setRenewalCount(subscription.getRenewalCount() + 1);
        subscription = subscriptionRepository.save(subscription);

        boolean paid = chargeForSubscription(subscription, "Subscription renewal");
        String planName = plan.getName();
        if (paid) {
            notificationService.createForSubscription(subscription, NotificationType.RENEWED,
                    "Subscription renewed", planName + " was renewed until " + newEnd.toLocalDate() + ".",
                    LocalDateTime.now());
        } else {
            notificationService.createForSubscription(subscription, NotificationType.PAYMENT_FAILED,
                    "Payment failed", "Payment for " + planName + " renewal failed or is pending.",
                    LocalDateTime.now());
        }
        log.info("Subscription {} renewed until {}", subscriptionId, newEnd);

        return subscription;
    }

    @Transactional
    public Subscription cancelSubscription(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found with id: " + subscriptionId));

        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setAutoRenew(false);
        log.info("Subscription {} cancelled (status set to CANCELLED)", subscriptionId);
        return subscriptionRepository.save(subscription);
    }

    private boolean chargeForSubscription(Subscription subscription, String description) {
        String ref = "SUB-" + subscription.getId();
        if (subscription.getRenewalCount() > 0) {
            ref += "-R" + subscription.getRenewalCount();
        }
        Map<String, Object> paymentRequest = Map.of(
                "userId", subscription.getUserId(),
                "amount", subscription.getPlan().getPrice().doubleValue(),
                "currency", "USD",
                "method", "MOCK_CARD",
                "description", description,
                "referenceId", ref
        );
        Map<String, Object> paymentResult = paymentClient.chargePayment(paymentRequest);
        log.info("Payment result for subscription {}: {}", subscription.getId(), paymentResult);
        return paymentResult != null && "SUCCESS".equalsIgnoreCase(String.valueOf(paymentResult.get("status")));
    }

    @Transactional
    public List<Subscription> getSubscriptionsByUser(Long userId) {
        return subscriptionRepository.findByUserId(userId);
    }

    @Transactional
    public List<Subscription> getAllSubscriptions() {
        return subscriptionRepository.findAll();
    }

    @Transactional
    public Subscription getSubscriptionById(Long subscriptionId) {
        return subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found with id: " + subscriptionId));
    }

    @Transactional
    public LifecycleCheckResult runLifecycleCheck() {
        int reminders = notificationService.generateExpiryReminders();
        int emails = subscriptionMailService.sendExpiryEmails();
        int renewed = renewDueSubscriptions();
        int expired = expireDueSubscriptions();
        return new LifecycleCheckResult(reminders, emails, renewed, expired);
    }

    @Transactional
    public int renewDueSubscriptions() {
        LocalDateTime renewalWindowEnd = LocalDateTime.now().plusHours(24);
        List<Subscription> due = subscriptionRepository.findByStatusAndAutoRenewTrue(SubscriptionStatus.ACTIVE)
                .stream()
                .filter(subscription -> !subscription.getEndDate().isAfter(renewalWindowEnd))
                .toList();

        int renewed = 0;
        for (Subscription subscription : due) {
            try {
                renewSubscription(subscription.getId());
                renewed++;
            } catch (RuntimeException e) {
                log.warn("Automatic renewal failed for subscription {}: {}", subscription.getId(), e.getMessage());
            }
        }
        return renewed;
    }

    @Transactional
    public int expireDueSubscriptions() {
        List<Subscription> due = subscriptionRepository.findByStatusAndEndDateBefore(
                SubscriptionStatus.ACTIVE, LocalDateTime.now());
        for (Subscription s : due) {
            String planName = s.getPlan() != null ? s.getPlan().getName() : "Subscription";
            notificationService.createForSubscription(s, NotificationType.EXPIRED,
                    "Subscription expired", planName + " expired on " + s.getEndDate().toLocalDate() + ".",
                    s.getEndDate());
            s.setStatus(SubscriptionStatus.EXPIRED);
            log.info("Subscription {} expired (end date {} passed)", s.getId(), s.getEndDate());
        }
        subscriptionRepository.saveAll(due);
        return due.size();
    }
}