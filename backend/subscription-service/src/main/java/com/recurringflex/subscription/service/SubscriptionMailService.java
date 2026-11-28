package com.recurringflex.subscription.service;

import com.recurringflex.subscription.client.UserClient;
import com.recurringflex.subscription.model.NotificationType;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class SubscriptionMailService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionMailService.class);

    private final SubscriptionRepository subscriptionRepository;
    private final UserClient userClient;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public SubscriptionMailService(SubscriptionRepository subscriptionRepository,
                                   UserClient userClient,
                                   NotificationService notificationService,
                                   EmailService emailService) {
        this.subscriptionRepository = subscriptionRepository;
        this.userClient = userClient;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    public int sendExpiryEmails() {
        if (!emailService.isEnabled()) {
            return 0;
        }
        LocalDateTime now = LocalDateTime.now();
        List<Subscription> due = subscriptionRepository.findByStatusAndEndDateBetween(
                SubscriptionStatus.ACTIVE, now.plusHours(71), now.plusHours(73));
        int sent = 0;
        for (Subscription subscription : due) {
            Map<String, Object> user = userClient.getUserById(subscription.getUserId());
            String email = user == null ? "" : asText(user.get("email"));
            if (!isValidEmail(email)) {
                log.warn("Skipping expiry email for subscription {}: no deliverable user email", subscription.getId());
                continue;
            }
            if (notificationService.hasNotification(
                    subscription, NotificationType.EMAIL_REMINDER, subscription.getEndDate())) {
                continue;
            }

            String planName = subscription.getPlan() != null ? subscription.getPlan().getName() : "Subscription";
            String verb = subscription.isAutoRenew() ? "renews" : "expires";
            String subject = "Your RecurringFlex subscription " + verb + " in 3 days";
            String body = "Hello " + displayName(user) + ",\n\n"
                    + "Your " + planName + " subscription " + verb + " on "
                    + subscription.getEndDate().toLocalDate() + ".\n\n"
                    + "Review your subscription in RecurringFlex before then.\n";
            try {
                emailService.send(email, subject, body);
                notificationService.createForSubscription(subscription, NotificationType.EMAIL_REMINDER,
                        "Expiry email sent", planName + " email reminder sent to " + email + ".",
                        subscription.getEndDate());
                sent++;
            } catch (RuntimeException e) {
                log.warn("Expiry email failed for subscription {}: {}", subscription.getId(), e.getMessage());
            }
        }
        return sent;
    }

    private String asText(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private boolean isValidEmail(String email) {
        return email.contains("@")
                && !"unknown".equalsIgnoreCase(email)
                && !"null".equalsIgnoreCase(email);
    }

    private String displayName(Map<String, Object> user) {
        String username = user == null ? "" : asText(user.get("username"));
        return username.isEmpty() || "null".equalsIgnoreCase(username) ? "there" : username;
    }
}
