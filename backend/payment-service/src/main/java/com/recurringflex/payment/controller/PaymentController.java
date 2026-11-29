package com.recurringflex.payment.controller;

import com.recurringflex.payment.model.Invoice;
import com.recurringflex.payment.model.Payment;
import com.recurringflex.payment.service.InvoiceService;
import com.recurringflex.payment.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final InvoiceService invoiceService;

    public PaymentController(PaymentService paymentService, InvoiceService invoiceService) {
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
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

    @GetMapping("/invoices/user/{userId}")
    public ResponseEntity<?> getInvoicesByUser(@PathVariable Long userId, Authentication authentication) {
        if (!canAccessUser(authentication, userId)) {
            return forbidden("You can only view your own invoices.");
        }
        return ResponseEntity.ok(invoiceService.getByUser(userId));
    }

    @GetMapping("/invoices/{invoiceNumber}")
    public ResponseEntity<?> getInvoice(@PathVariable String invoiceNumber, Authentication authentication) {
        try {
            Invoice invoice = invoiceService.getByNumber(invoiceNumber);
            if (!canAccessUser(authentication, invoice.getUserId())) {
                return forbidden("You can only view your own invoices.");
            }
            return ResponseEntity.ok(invoice);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error(e));
        }
    }

    @PreAuthorize("hasRole('ADMIN') or hasRole('USER') or hasRole('SERVICE')")
    @GetMapping
    public ResponseEntity<?> getAll() {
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
