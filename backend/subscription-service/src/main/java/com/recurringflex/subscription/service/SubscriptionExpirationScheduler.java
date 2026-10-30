package com.recurringflex.subscription.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SubscriptionExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionExpirationScheduler.class);

    private final SubscriptionService subscriptionService;

    public SubscriptionExpirationScheduler(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @Scheduled(cron = "0 */1 * * * *")
    public void checkExpiredSubscriptions() {
        int renewed = subscriptionService.renewDueSubscriptions();
        int expired = subscriptionService.expireDueSubscriptions();
        if (renewed > 0) {
            log.info("Scheduler renewed {} subscription(s) before expiry", renewed);
        }
        if (expired > 0) {
            log.info("Scheduler marked {} subscription(s) as EXPIRED", expired);
        }
    }
}
