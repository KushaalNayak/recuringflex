package com.recurringflex.subscription.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true")
public class SubscriptionExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionExpirationScheduler.class);

    private final SubscriptionService subscriptionService;

    public SubscriptionExpirationScheduler(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @Scheduled(cron = "0 0 * * * *")
    public void checkExpiredSubscriptions() {
        SubscriptionService.LifecycleCheckResult result = subscriptionService.runLifecycleCheck();
        if (result.reminders() > 0 || result.emails() > 0 || result.renewed() > 0 || result.expired() > 0) {
            log.info("Lifecycle check created {} reminder(s), sent {} email(s), renewed {} subscription(s), expired {} subscription(s)",
                    result.reminders(), result.emails(), result.renewed(), result.expired());
        }
    }
}
