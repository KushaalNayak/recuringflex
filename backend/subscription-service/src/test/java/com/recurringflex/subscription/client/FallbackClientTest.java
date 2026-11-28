package com.recurringflex.subscription.client;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FallbackClientTest {

    @Test
    void userClientFallbackReturnsPlaceholderUser() {
        UserClient client = new UserClientFallback().create(cause("user-service down"));

        Map<String, Object> user = client.getUserById(42L);

        assertThat(user).containsEntry("id", 42L)
                .containsEntry("username", "unknown")
                .containsEntry("email", "unknown");
    }

    @Test
    void paymentClientFallbackReturnsPendingChargeAndEmptyHistory() {
        PaymentClient client = new PaymentClientFallback().create(cause("payment-service down"));

        assertThat(client.chargePayment(Map.of("userId", 42L)))
                .containsEntry("status", "PENDING");
        assertThat(client.getPaymentsByUser(42L)).isEmpty();
        assertThat(client.getAllPayments()).isEmpty();
    }

    private RuntimeException cause(String message) {
        RuntimeException exception = new RuntimeException(message);
        exception.setStackTrace(new StackTraceElement[0]);
        return exception;
    }
}
