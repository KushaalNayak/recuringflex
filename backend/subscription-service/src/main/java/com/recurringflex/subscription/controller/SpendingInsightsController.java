package com.recurringflex.subscription.controller;

import com.recurringflex.subscription.model.SpendingInsightsResponse;
import com.recurringflex.subscription.service.SpendingInsightsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class SpendingInsightsController {

    private final SpendingInsightsService spendingInsightsService;

    public SpendingInsightsController(SpendingInsightsService spendingInsightsService) {
        this.spendingInsightsService = spendingInsightsService;
    }

    @GetMapping("/spending")
    public ResponseEntity<?> getSpendingInsights(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Authentication required"));
        }

        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = from == null || from.isBlank() ? LocalDate.now().minusMonths(12) : LocalDate.parse(from);
            endDate = to == null || to.isBlank() ? LocalDate.now() : LocalDate.parse(to);
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Dates must use yyyy-MM-dd format"));
        }
        if (startDate.isAfter(endDate)) {
            return ResponseEntity.badRequest().body(Map.of("error", "from must not be after to"));
        }

        Long userId = isPrivileged(authentication) ? null : parseUserId(authentication);
        if (userId == null && !isPrivileged(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Invalid authenticated user"));
        }

        SpendingInsightsResponse response = spendingInsightsService.getInsights(userId, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.getName() != null;
    }

    private boolean isPrivileged(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_SERVICE".equals(authority.getAuthority()));
    }

    private Long parseUserId(Authentication authentication) {
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
