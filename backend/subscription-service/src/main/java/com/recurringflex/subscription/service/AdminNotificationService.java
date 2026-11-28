package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.NotificationType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class AdminNotificationService {

    private final NotificationService notificationService;

    public AdminNotificationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Transactional
    public int send(List<Long> userIds, String title, String message) {
        if (userIds == null || userIds.isEmpty() || userIds.stream().anyMatch(Objects::isNull)) {
            throw new RuntimeException("User id is required");
        }
        int created = 0;
        for (Long userId : userIds) {
            notificationService.createForUser(userId, NotificationType.ADMIN_MESSAGE, title, message);
            created++;
        }
        return created;
    }
}
