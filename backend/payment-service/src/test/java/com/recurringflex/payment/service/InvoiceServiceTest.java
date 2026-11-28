package com.recurringflex.payment.service;

import com.recurringflex.payment.model.Invoice;
import com.recurringflex.payment.model.Payment;
import com.recurringflex.payment.repository.InvoiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @InjectMocks
    private InvoiceService service;

    @Test
    void successfulPaymentProducesPaidInvoice() {
        Payment payment = payment("SUCCESS");
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Invoice invoice = service.createForPayment(payment);

        ArgumentCaptor<Invoice> captor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository).save(captor.capture());
        assertThat(captor.getValue().getInvoiceNumber()).isEqualTo("INV-SUB-77");
        assertThat(invoice.getUserId()).isEqualTo(42L);
        assertThat(invoice.getPaymentId()).isEqualTo(11L);
        assertThat(invoice.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(9.99));
        assertThat(invoice.getCurrency()).isEqualTo("USD");
        assertThat(invoice.getStatus()).isEqualTo("PAID");
    }

    @Test
    void failedPaymentDoesNotProduceInvoice() {
        assertThat(service.createForPayment(payment("FAILED"))).isNull();
        verifyNoInteractions(invoiceRepository);
    }

    @Test
    void invoiceCanBeLookedUpByNumberAndByUser() {
        Invoice invoice = new Invoice("INV-SUB-77", 11L, 42L, BigDecimal.TEN, "USD", "PAID");
        when(invoiceRepository.findByInvoiceNumber("INV-SUB-77")).thenReturn(Optional.of(invoice));
        when(invoiceRepository.findByUserIdOrderByIssuedAtDesc(42L)).thenReturn(List.of(invoice));

        assertThat(service.getByNumber("INV-SUB-77")).isSameAs(invoice);
        assertThat(service.getByUser(42L)).containsExactly(invoice);
    }

    @Test
    void missingInvoiceThrowsDescriptiveError() {
        when(invoiceRepository.findByInvoiceNumber("INV-MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByNumber("INV-MISSING"))
                .hasMessage("Invoice not found: INV-MISSING");
    }

    private Payment payment(String status) {
        Payment payment = new Payment(42L, BigDecimal.valueOf(9.99), "USD", "MOCK_CARD",
                status, "SUB-77", "desc");
        payment.setId(11L);
        return payment;
    }
}
