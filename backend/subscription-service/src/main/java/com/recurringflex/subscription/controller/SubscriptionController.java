package com.recurringflex.subscription.controller;

import com.recurringflex.subscription.model.ActivateRequest;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.service.SubscriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<?> activate(@RequestBody ActivateRequest request, Authentication authentication) {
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

    @GetMapping
    public ResponseEntity<?> getAll(Authentication authentication) {
        if (!hasRole(authentication, "ADMIN") && !hasRole(authentication, "SERVICE")) {
            return forbidden("Only workspace managers can view all subscriptions.");
        }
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

    @GetMapping("/expire-due")
    public ResponseEntity<?> expireDue(Authentication authentication) {
        if (!hasRole(authentication, "ADMIN") && !hasRole(authentication, "SERVICE")) {
            return forbidden("Only workspace managers can run the lifecycle check.");
        }
        int renewed = subscriptionService.renewDueSubscriptions();
        int expired = subscriptionService.expireDueSubscriptions();
        return ResponseEntity.ok(Map.of("renewed", renewed, "expired", expired));
    }

    private boolean canAccessUser(Authentication authentication, Long userId) {
        return userId != null && (hasRole(authentication, "ADMIN")
                || hasRole(authentication, "SERVICE")
                || (authentication != null && userId.toString().equals(authentication.getName())));
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private ResponseEntity<Map<String, String>> forbidden(String message) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", message));
    }

    private Map<String, String> error(RuntimeException exception) {
        return Map.of("error", exception.getMessage() == null ? "Request failed" : exception.getMessage());
    }
}
