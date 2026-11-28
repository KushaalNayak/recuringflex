package com.recurringflex.subscription.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionExpirationSchedulerTest {

    @Mock
    private SubscriptionService subscriptionService;

    @InjectMocks
    private SubscriptionExpirationScheduler scheduler;

    @Test
    void scheduledCheckRunsTheFullLifecycleCheck() {
        when(subscriptionService.runLifecycleCheck())
                .thenReturn(new SubscriptionService.LifecycleCheckResult(1, 2, 1));

        scheduler.checkExpiredSubscriptions();

        verify(subscriptionService).runLifecycleCheck();
    }
}
