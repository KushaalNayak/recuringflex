package com.recurringflex.subscription.controller;

import com.recurringflex.subscription.model.ActivateRequest;
import jakarta.validation.Valid;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.service.SubscriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PostMapping("/activate")
    public ResponseEntity<?> activate(@Valid @RequestBody ActivateRequest request, Authentication authentication) {
        if (!canAccessUser(authentication, request.getUserId())) {
            return forbidden("You can only activate a subscription for your own account.");
        }
        try {
            Subscription subscription = subscriptionService.activateSubscription(
                    request.getUserId(), request.getPlanId(), request.isAutoRenew());
            return ResponseEntity.ok(subscription);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(error(e));
        }
    }

    @PostMapping("/{id}/renew")
    public ResponseEntity<?> renew(@PathVariable Long id, Authentication authentication) {
        try {
            Subscription subscription = subscriptionService.getSubscriptionById(id);
            if (!canAccessUser(authentication, subscription.getUserId())) {
                return forbidden("You can only renew your own subscriptions.");
            }
            return ResponseEntity.ok(subscriptionService.renewSubscription(id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(error(e));
        }
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable Long id, Authentication authentication) {
        try {
            Subscription subscription = subscriptionService.getSubscriptionById(id);
            if (!canAccessUser(authentication, subscription.getUserId())) {
                return forbidden("You can only cancel your own subscriptions.");
            }
            return ResponseEntity.ok(subscriptionService.cancelSubscription(id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(error(e));
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<?> getAll() {
        return ResponseEntity.ok(subscriptionService.getAllSubscriptions());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getByUser(@PathVariable Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only view your own subscriptions.");
        }
        return ResponseEntity.ok(subscriptionService.getSubscriptionsByUser(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id, Authentication authentication) {
        try {
            Subscription subscription = subscriptionService.getSubscriptionById(id);
            if (!canAccessUser(authentication, subscription.getUserId())) {
                return forbidden("You can only view your own subscriptions.");
            }
            return ResponseEntity.ok(subscription);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error(e));
        }
    }

    @PreAuthorize("hasRole('ADMIN') or hasRole('USER')")
    @PostMapping("/expire-due")
    public ResponseEntity<?> expireDue() {
        SubscriptionService.LifecycleCheckResult result = subscriptionService.runLifecycleCheck();
        return ResponseEntity.ok(Map.of(
                "reminders", result.reminders(),
                "emails", result.emails(),
                "renewed", result.renewed(),
                "expired", result.expired()));
    }

    private boolean canAccessUser(Authentication authentication, Long userId) {
        if (userId == null || authentication == null || authentication.getName() == null) {
            return false;
        }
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
