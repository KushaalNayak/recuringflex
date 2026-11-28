package com.recurringflex.subscription.repository;

import com.recurringflex.subscription.model.Notification;
import com.recurringflex.subscription.model.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findAllByOrderByCreatedAtDesc();
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Notification> findByUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndReadFalse(Long userId);
    boolean existsByUserIdAndSubscriptionIdAndTypeAndEventDate(
            Long userId, Long subscriptionId, NotificationType type, LocalDateTime eventDate);
}
