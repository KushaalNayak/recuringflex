package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.Notification;
import com.recurringflex.subscription.model.NotificationType;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.NotificationRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @InjectMocks
    private NotificationService service;

    @Test
    void generateExpiryRemindersCreatesOneReminderPerDueSubscription() {
        Subscription subscription = subscription();
        when(subscriptionRepository.findByStatusAndEndDateBetween(
                eq(SubscriptionStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(subscription));
        when(notificationRepository.existsByUserIdAndSubscriptionIdAndTypeAndEventDate(
                42L, 7L, NotificationType.EXPIRY_REMINDER, subscription.getEndDate()))
                .thenReturn(false);
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        int created = service.generateExpiryReminders();

        assertThat(created).isEqualTo(1);
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(42L);
        assertThat(saved.getSubscriptionId()).isEqualTo(7L);
        assertThat(saved.getType()).isEqualTo(NotificationType.EXPIRY_REMINDER);
        assertThat(saved.getEventDate()).isEqualTo(subscription.getEndDate());
        assertThat(saved.getMessage()).contains("Pro renews on");
    }

    @Test
    void generateExpiryRemindersDoesNotDuplicateExistingNotifications() {
        Subscription subscription = subscription();
        when(subscriptionRepository.findByStatusAndEndDateBetween(
                eq(SubscriptionStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(subscription));
        when(notificationRepository.existsByUserIdAndSubscriptionIdAndTypeAndEventDate(
                42L, 7L, NotificationType.EXPIRY_REMINDER, subscription.getEndDate()))
                .thenReturn(true);

        assertThat(service.generateExpiryReminders()).isZero();
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markReadOnlyAllowsTheNotificationOwner() {
        Notification notification = new Notification(42L, 7L, NotificationType.EXPIRED,
                "Subscription expired", "Pro expired", LocalDateTime.now());
        notification.setId(5L);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(notification)).thenReturn(notification);

        Notification updated = service.markRead(5L, 42L);

        assertThat(updated.isRead()).isTrue();
        assertThatThrownBy(() -> service.markRead(5L, 43L))
                .hasMessage("You are not allowed to modify this notification");
    }

    @Test
    void createForUserSavesAdminNotificationWithSentinelSubscriptionId() {
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createForUser(42L, NotificationType.ADMIN_MESSAGE, "Hello", "Body");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(42L);
        assertThat(saved.getSubscriptionId()).isEqualTo(0L);
        assertThat(saved.getType()).isEqualTo(NotificationType.ADMIN_MESSAGE);
        assertThat(saved.getTitle()).isEqualTo("Hello");
        assertThat(saved.getMessage()).isEqualTo("Body");
    }

    private Subscription subscription() {
        Plan plan = new Plan("Pro", "desc", "features", new BigDecimal("9.99"), BillingCycle.MONTHLY, 30);
        plan.setId(3L);
        LocalDateTime end = LocalDateTime.now().plusHours(24);
        Subscription subscription = new Subscription(42L, plan, SubscriptionStatus.ACTIVE,
                end.minusDays(30), end, true);
        subscription.setId(7L);
        return subscription;
    }
}
