package com.recurringflex.payment.service;

import com.recurringflex.payment.model.Payment;
import com.recurringflex.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private PaymentService service;

    @Test
    void positiveAmountIsAuthorizedAndPersisted() {
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(11L);
            return payment;
        });

        Payment result = service.charge(Map.of(
                "userId", 42L,
                "amount", "29.99",
                "currency", "USD",
                "method", "MOCK_CARD",
                "description", "Pro plan",
                "referenceId", "SUB-1"));

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        Payment saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(42L);
        assertThat(saved.getAmount()).isEqualByComparingTo(new BigDecimal("29.99"));
        assertThat(saved.getStatus()).isEqualTo("SUCCESS");
        assertThat(saved.getReferenceId()).isEqualTo("SUB-1");
        assertThat(saved.getDescription()).isEqualTo("Pro plan");
        assertThat(result.getId()).isEqualTo(11L);
        verify(invoiceService).createForPayment(result);
    }

    @Test
    void simulatedFailureAlwaysProducesFailedPayment() {
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment result = service.charge(Map.of(
                "userId", 42L,
                "amount", "29.99",
                "simulateFailure", true));

        assertThat(result.getStatus()).isEqualTo("FAILED");
        assertThat(result.getCurrency()).isEqualTo("USD");
        assertThat(result.getPaymentMethod()).isEqualTo("MOCK_CARD");
        assertThat(result.getDescription()).isEqualTo("Subscription payment");
        assertThat(result.getReferenceId()).startsWith("REF-");
        verify(invoiceService, never()).createForPayment(any());
    }

    @Test
    void zeroAndNegativeAmountsAreRejected() {
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Payment zero = service.charge(Map.of("userId", 42L, "amount", "0"));
        Payment negative = service.charge(Map.of("userId", 42L, "amount", "-5.00"));

        assertThat(zero.getStatus()).isEqualTo("FAILED");
        assertThat(negative.getStatus()).isEqualTo("FAILED");
    }

    @Test
    void queryMethodsDelegateToRepository() {
        Payment payment = new Payment(42L, BigDecimal.ONE, "USD", "MOCK_CARD", "SUCCESS", "REF-1", "desc");
        when(paymentRepository.findByUserIdOrderByCreatedAtDesc(42L)).thenReturn(List.of(payment));
        when(paymentRepository.findAll()).thenReturn(List.of(payment));

        assertThat(service.getPaymentsByUser(42L)).containsExactly(payment);
        assertThat(service.getAllPayments()).containsExactly(payment);
    }
}
