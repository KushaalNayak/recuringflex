package com.recurringflex.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void successfulChargeGeneratesInvoiceAvailableToOwner() throws Exception {
        String token = token(42L, "USER");

        mockMvc.perform(post("/api/payments/charge")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", 42, "amount", "19.99", "referenceId", "SUB-900"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        mockMvc.perform(get("/api/payments/invoices/user/42").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-SUB-900"))
                .andExpect(jsonPath("$[0].status").value("PAID"));

        mockMvc.perform(get("/api/payments/invoices/INV-SUB-900").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(19.99));
    }

    @Test
    void simulatedFailureDoesNotGenerateInvoice() throws Exception {
        String token = token(43L, "USER");

        mockMvc.perform(post("/api/payments/charge")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", 43, "amount", "19.99", "referenceId", "SUB-901",
                                "simulateFailure", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));

        mockMvc.perform(get("/api/payments/invoices/user/43").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void anotherUsersInvoiceIsForbidden() throws Exception {
        mockMvc.perform(get("/api/payments/invoices/user/42")
                        .header("Authorization", "Bearer " + token(7L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanListAllPayments() throws Exception {
        mockMvc.perform(get("/api/payments")
                        .header("Authorization", "Bearer " + token(1L, "USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/payments")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN")))
                .andExpect(status().isOk());
    }

    private String token(long userId, String role) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("username", "user" + userId)
                .claim("role", role)
                .setExpiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(Keys.hmacShaKeyFor("RecurringFlexSuperSecretKeyForJWT2024JwtHmacSha256"
                        .getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
