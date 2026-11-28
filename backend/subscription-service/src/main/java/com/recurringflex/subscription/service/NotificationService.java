package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.Notification;
import com.recurringflex.subscription.model.NotificationType;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.NotificationRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final long ADMIN_NOTIFICATION_SUBSCRIPTION_ID = 0L;

    private final NotificationRepository notificationRepository;
    private final SubscriptionRepository subscriptionRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               SubscriptionRepository subscriptionRepository) {
        this.notificationRepository = notificationRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Transactional
    public int generateExpiryReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Subscription> due = subscriptionRepository.findByStatusAndEndDateBetween(
                SubscriptionStatus.ACTIVE, now.plusHours(23), now.plusHours(25));
        int created = 0;
        for (Subscription subscription : due) {
            String verb = subscription.isAutoRenew() ? "renews" : "expires";
            String message = planName(subscription) + " " + verb + " on "
                    + subscription.getEndDate().toLocalDate() + ".";
            if (createOnce(subscription, NotificationType.EXPIRY_REMINDER,
                    "Subscription reminder", message, subscription.getEndDate())) {
                created++;
            }
        }
        return created;
    }

    @Transactional
    public boolean createForSubscription(Subscription subscription, NotificationType type,
                                         String title, String message, LocalDateTime eventDate) {
        return createOnce(subscription, type, title, message, eventDate);
    }

    @Transactional
    public void createForUser(Long userId, NotificationType type, String title, String message) {
        notificationRepository.save(new Notification(
                userId, ADMIN_NOTIFICATION_SUBSCRIPTION_ID, type, title, message, LocalDateTime.now()));
    }

    @Transactional(readOnly = true)
    public boolean hasNotification(Subscription subscription, NotificationType type, LocalDateTime eventDate) {
        return notificationRepository.existsByUserIdAndSubscriptionIdAndTypeAndEventDate(
                subscription.getUserId(), subscription.getId(), type, eventDate);
    }

    @Transactional(readOnly = true)
    public List<Notification> getAll() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Notification> getForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<Notification> getUnreadForUser(Long userId) {
        return notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public Notification markRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw new RuntimeException("You are not allowed to modify this notification");
        }
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {
        List<Notification> unread = getUnreadForUser(userId);
        unread.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    private boolean createOnce(Subscription subscription, NotificationType type,
                               String title, String message, LocalDateTime eventDate) {
        if (hasNotification(subscription, type, eventDate)) {
            return false;
        }
        try {
            notificationRepository.save(new Notification(
                    subscription.getUserId(), subscription.getId(), type, title, message, eventDate));
            return true;
        } catch (DataIntegrityViolationException e) {
            log.debug("Duplicate notification ignored for subscription {}", subscription.getId());
            return false;
        }
    }

    private String planName(Subscription subscription) {
        return subscription.getPlan() != null ? subscription.getPlan().getName() : "Subscription";
    }
}
