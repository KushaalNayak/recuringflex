package com.recurringflex.subscription.service;

import com.recurringflex.subscription.client.UserClient;
import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.NotificationType;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionMailServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private UserClient userClient;

    @Mock
    private NotificationService notificationService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private SubscriptionMailService service;

    @Test
    void sendsThreeDayExpiryEmailAndRecordsItOnce() {
        Subscription subscription = subscription();
        when(emailService.isEnabled()).thenReturn(true);
        when(subscriptionRepository.findByStatusAndEndDateBetween(
                eq(SubscriptionStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(subscription));
        when(userClient.getUserById(42L))
                .thenReturn(Map.of("id", 42, "username", "alice", "email", "alice@example.com"));
        when(notificationService.hasNotification(
                subscription, NotificationType.EMAIL_REMINDER, subscription.getEndDate()))
                .thenReturn(false);

        int sent = service.sendExpiryEmails();

        assertThat(sent).isEqualTo(1);
        verify(emailService).send(eq("alice@example.com"),
                argThat(subject -> subject.contains("3 days")),
                argThat(body -> body.contains("Pro") && body.contains("alice")));
        verify(notificationService).createForSubscription(eq(subscription),
                eq(NotificationType.EMAIL_REMINDER), eq("Expiry email sent"), anyString(),
                eq(subscription.getEndDate()));
    }

    @Test
    void skipsSubscriptionsWithoutDeliverableEmail() {
        Subscription subscription = subscription();
        when(emailService.isEnabled()).thenReturn(true);
        when(subscriptionRepository.findByStatusAndEndDateBetween(
                eq(SubscriptionStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(subscription));
        when(userClient.getUserById(42L))
                .thenReturn(Map.of("id", 42, "username", "alice", "email", "unknown"));

        assertThat(service.sendExpiryEmails()).isZero();
        verify(emailService, never()).send(anyString(), anyString(), anyString());
        verify(notificationService, never()).createForSubscription(
                any(), any(), anyString(), anyString(), any(LocalDateTime.class));
    }

    @Test
    void doesNothingWhenMailIsDisabled() {
        when(emailService.isEnabled()).thenReturn(false);

        assertThat(service.sendExpiryEmails()).isZero();
        verifyNoInteractions(subscriptionRepository);
    }

    private Subscription subscription() {
        Plan plan = new Plan("Pro", "desc", "features", new BigDecimal("9.99"), BillingCycle.MONTHLY, 30);
        plan.setId(3L);
        LocalDateTime end = LocalDateTime.now().plusHours(72);
        Subscription subscription = new Subscription(42L, plan, SubscriptionStatus.ACTIVE,
                end.minusDays(30), end, true);
        subscription.setId(7L);
        return subscription;
    }
}
