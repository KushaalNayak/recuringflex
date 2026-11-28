package com.recurringflex.payment.controller;

import com.recurringflex.payment.model.Invoice;
import com.recurringflex.payment.model.Payment;
import com.recurringflex.payment.service.InvoiceService;
import com.recurringflex.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private Authentication authentication;

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private PaymentController controller;

    @Test
    void chargeRequiresAuthenticatedCaller() {
        Map<String, Object> request = Map.of("userId", 42L, "amount", "9.99");

        ResponseEntity<?> result = controller.charge(request, null);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verifyNoInteractions(paymentService);
    }

    @Test
    void chargeReturnsPaymentForAuthenticatedCaller() {
        Map<String, Object> request = Map.of("userId", 42L, "amount", "9.99");
        Payment payment = payment();
        when(authentication.getName()).thenReturn("42");
        when(paymentService.charge(request)).thenReturn(payment);

        ResponseEntity<?> result = controller.charge(request, authentication);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isSameAs(payment);
    }

    @Test
    void chargeWithoutUserIdIsBadRequest() {
        ResponseEntity<?> result = controller.charge(Map.of("amount", "9.99"), authentication);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isEqualTo(Map.of("error", "User is required"));
        verifyNoInteractions(paymentService);
    }

    @Test
    void getByUserEnforcesAuthentication() {
        when(authentication.getName()).thenReturn("42");
        when(paymentService.getPaymentsByUser(42L)).thenReturn(List.of(payment()));

        assertThat(controller.getByUser(42L, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(controller.getByUser(42L, authentication).getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(paymentService).getPaymentsByUser(42L);
    }

    @Test
    void getAllReturnsAllPayments() {
        when(paymentService.getAllPayments()).thenReturn(List.of(payment()));

        ResponseEntity<?> result = controller.getAll();

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(paymentService).getAllPayments();
    }

    @Test
    void anotherUsersPaymentIsForbiddenEvenWhenAuthenticated() {
        Map<String, Object> request = Map.of("userId", 42L, "amount", "9.99");
        when(authentication.getName()).thenReturn("7");

        ResponseEntity<?> result = controller.charge(request, authentication);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verifyNoInteractions(paymentService);
    }

    @Test
    void adminCanChargeForAnyUser() {
        Map<String, Object> request = Map.of("userId", 42L, "amount", "9.99");
        when(authentication.getName()).thenReturn("1");
        org.mockito.Mockito.doReturn(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .when(authentication).getAuthorities();
        when(paymentService.charge(request)).thenReturn(payment());

        assertThat(controller.charge(request, authentication).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void invoiceEndpointsReturnOwnInvoiceAndRejectAnotherUser() {
        Invoice invoice = new Invoice("INV-REF-1", 11L, 42L, BigDecimal.valueOf(9.99), "USD", "PAID");
        when(authentication.getName()).thenReturn("42");
        when(invoiceService.getByNumber("INV-REF-1")).thenReturn(invoice);
        when(invoiceService.getByUser(42L)).thenReturn(List.of(invoice));

        assertThat(controller.getInvoice("INV-REF-1", authentication).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(controller.getInvoicesByUser(42L, authentication).getStatusCode()).isEqualTo(HttpStatus.OK);

        when(authentication.getName()).thenReturn("7");
        assertThat(controller.getInvoice("INV-REF-1", authentication).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(controller.getInvoicesByUser(42L, authentication).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private Payment payment() {
        return new Payment(42L, BigDecimal.valueOf(9.99), "USD", "MOCK_CARD", "SUCCESS", "REF-1", "desc");
    }
}
