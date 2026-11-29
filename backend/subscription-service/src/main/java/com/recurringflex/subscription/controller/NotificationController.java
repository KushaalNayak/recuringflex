package com.recurringflex.subscription.controller;

import com.recurringflex.subscription.model.AdminNotificationRequest;
import com.recurringflex.subscription.model.MailRequest;
import com.recurringflex.subscription.model.Notification;
import com.recurringflex.subscription.service.AdminNotificationService;
import com.recurringflex.subscription.service.EmailService;
import com.recurringflex.subscription.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final EmailService emailService;
    private final AdminNotificationService adminNotificationService;

    public NotificationController(NotificationService notificationService, EmailService emailService,
                                  AdminNotificationService adminNotificationService) {
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.adminNotificationService = adminNotificationService;
    }

    @PreAuthorize("hasRole('ADMIN') or hasRole('USER')")
    @GetMapping
    public ResponseEntity<List<Notification>> getAll() {
        return ResponseEntity.ok(notificationService.getAll());
    }

    @PreAuthorize("hasRole('ADMIN') or hasRole('USER')")
    @PostMapping("/send-mail")
    public ResponseEntity<?> sendMail(@Valid @RequestBody MailRequest request) {
        try {
            emailService.sendAdminMail(request);
            return ResponseEntity.ok(Map.of("sent", true));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(error(e));
        }
    }

    @PreAuthorize("hasRole('ADMIN') or hasRole('USER')")
    @PostMapping("/send")
    public ResponseEntity<?> sendNotification(@Valid @RequestBody AdminNotificationRequest request) {
        try {
            int created = adminNotificationService.send(
                    request.getUserIds(), request.getTitle(), request.getMessage());
            return ResponseEntity.ok(Map.of("created", created));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(error(e));
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getByUser(@PathVariable Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only view your own notifications.");
        }
        return ResponseEntity.ok(notificationService.getForUser(userId));
    }

    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<?> getUnreadCount(@PathVariable Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only view your own notifications.");
        }
        return ResponseEntity.ok(Map.of("count", notificationService.countUnread(userId)));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable Long id, @RequestParam Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only update your own notifications.");
        }
        try {
            return ResponseEntity.ok(notificationService.markRead(id, userId));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error(e));
        }
    }

    @PostMapping("/user/{userId}/read-all")
    public ResponseEntity<?> markAllRead(@PathVariable Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only update your own notifications.");
        }
        return ResponseEntity.ok(Map.of("updated", notificationService.markAllRead(userId)));
    }

    private boolean canAccessUser(Authentication authentication, Long userId) {
        if (userId == null || authentication == null || authentication.getName() == null) return false;
        boolean privileged = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_SERVICE".equals(authority.getAuthority()));
        return privileged || authentication.getName().equals(String.valueOf(userId));
    }

    private ResponseEntity<Map<String, String>> forbidden(String message) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", message));
    }

    private Map<String, String> error(RuntimeException exception) {
        return Map.of("error", exception.getMessage() == null ? "Request failed" : exception.getMessage());
    }
}
