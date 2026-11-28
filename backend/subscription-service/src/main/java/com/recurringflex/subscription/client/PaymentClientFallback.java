package com.recurringflex.subscription.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class PaymentClientFallback implements FallbackFactory<PaymentClient> {

    private static final Logger log = LoggerFactory.getLogger(PaymentClientFallback.class);

    @Override
    public PaymentClient create(Throwable cause) {
        log.error("Payment service call failed, using fallback", cause);
        return new PaymentClient() {
            @Override
            public Map<String, Object> chargePayment(Map<String, Object> request) {
                log.warn("Fallback: payment charge failed");
                return Map.of("status", "PENDING", "message", "Payment service unavailable, will retry");
            }

            @Override
            public List<Map<String, Object>> getPaymentsByUser(Long userId) {
                return List.of();
            }

            @Override
            public List<Map<String, Object>> getAllPayments() {
                return List.of();
            }
        };
    }
}