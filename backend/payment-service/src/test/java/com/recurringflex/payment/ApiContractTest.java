package com.recurringflex.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recurringflex.payment.model.Invoice;
import com.recurringflex.payment.model.Payment;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ApiContractTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void paymentKeepsClientContractFieldNames() throws Exception {
        Payment payment = new Payment(9L, new BigDecimal("19.99"), "USD", "CARD",
                "SUCCESS", "SUB-9", "Subscription charge");
        payment.setId(4L);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(payment));

        assertThat(json.get("id").asLong()).isEqualTo(4L);
        assertThat(json.get("userId").asLong()).isEqualTo(9L);
        assertThat(json.get("amount").asText()).isEqualTo("19.99");
        assertThat(json.get("currency").asText()).isEqualTo("USD");
        assertThat(json.get("status").asText()).isEqualTo("SUCCESS");
        assertThat(json.get("referenceId").asText()).isEqualTo("SUB-9");
    }

    @Test
    void invoiceKeepsNewFeatureContractFieldNames() throws Exception {
        Invoice invoice = new Invoice("INV-20261128-ABCD", 4L, 9L,
                new BigDecimal("19.99"), "USD", "PAID");
        invoice.setId(2L);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(invoice));

        assertThat(json.get("id").asLong()).isEqualTo(2L);
        assertThat(json.get("invoiceNumber").asText()).isEqualTo("INV-20261128-ABCD");
        assertThat(json.get("paymentId").asLong()).isEqualTo(4L);
        assertThat(json.get("userId").asLong()).isEqualTo(9L);
        assertThat(json.get("amount").asText()).isEqualTo("19.99");
        assertThat(json.get("status").asText()).isEqualTo("PAID");
    }
}
