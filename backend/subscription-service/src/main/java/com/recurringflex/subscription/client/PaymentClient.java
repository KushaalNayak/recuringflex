package com.recurringflex.subscription.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "PAYMENT-SERVICE", url = "${PAYMENT_SERVICE_URL:http://127.0.0.1:8083}", fallbackFactory = PaymentClientFallback.class)
public interface PaymentClient {

    @PostMapping("/api/payments/charge")
    Map<String, Object> chargePayment(@RequestBody Map<String, Object> request);

    @GetMapping("/api/payments/user/{userId}")
    java.util.List<Map<String, Object>> getPaymentsByUser(@PathVariable("userId") Long userId);

    @GetMapping("/api/payments")
    java.util.List<Map<String, Object>> getAllPayments();
}