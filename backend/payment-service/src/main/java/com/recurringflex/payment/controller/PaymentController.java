package com.recurringflex.payment.controller;

import com.recurringflex.payment.model.Payment;
import com.recurringflex.payment.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/charge")
    public ResponseEntity<?> charge(@RequestBody Map<String, Object> request, Authentication authentication) {
        try {
            Long userId = getUserId(request);
            if (!canAccessUser(authentication, userId)) {
                return forbidden("You can only authorize payments for your own account.");
            }
            return ResponseEntity.ok(paymentService.charge(request));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(error(e));
        }
    }

    @GetMapping
    public ResponseEntity<?> getAll(Authentication authentication) {
        if (!hasRole(authentication, "ADMIN")) {
            return forbidden("Only workspace managers can view all payments.");
        }
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getByUser(@PathVariable Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only view your own payments.");
        }
        return ResponseEntity.ok(paymentService.getPaymentsByUser(userId));
    }

    private Long getUserId(Map<String, Object> request) {
        Object value = request.get("userId");
        if (value == null) {
            throw new RuntimeException("User is required");
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new RuntimeException("Invalid user");
        }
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
