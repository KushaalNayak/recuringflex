package com.recurringflex.payment.service;

import com.recurringflex.payment.model.Payment;
import com.recurringflex.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final InvoiceService invoiceService;

    public PaymentService(PaymentRepository paymentRepository, InvoiceService invoiceService) {
        this.paymentRepository = paymentRepository;
        this.invoiceService = invoiceService;
    }

    public Payment charge(Map<String, Object> request) {
        Long userId = Long.valueOf(String.valueOf(request.get("userId")));
        BigDecimal amount = new BigDecimal(String.valueOf(request.get("amount")));
        String currency = (String) request.getOrDefault("currency", "USD");
        String method = (String) request.getOrDefault("method", "MOCK_CARD");
        String description = (String) request.getOrDefault("description", "Subscription payment");
        String referenceId = (String) request.getOrDefault("referenceId", "REF-" + UUID.randomUUID());

        String status;
        boolean simulationFailure = Boolean.parseBoolean(String.valueOf(request.getOrDefault("simulateFailure", false)));

        if (simulationFailure) {
            status = "FAILED";
        } else if (amount.compareTo(BigDecimal.ZERO) > 0) {
            status = "SUCCESS";
        } else {
            status = "FAILED";
        }

        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Payment payment = new Payment(userId, amount, currency, method, status, referenceId, description);
        payment = paymentRepository.save(payment);
        log.info("Mock payment authorization [{}] reference={} amount={} {}", payment.getId(), referenceId, amount, status);
        if ("SUCCESS".equals(status)) {
            invoiceService.createForPayment(payment);
        }
        return payment;
    }

    public List<Payment> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }
}