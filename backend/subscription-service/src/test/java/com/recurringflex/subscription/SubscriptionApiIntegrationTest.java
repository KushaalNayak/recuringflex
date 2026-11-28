package com.recurringflex.subscription;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import com.recurringflex.subscription.client.PaymentClient;
import com.recurringflex.subscription.client.UserClient;
import com.recurringflex.subscription.model.MailRequest;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import com.recurringflex.subscription.repository.PlanRepository;
import com.recurringflex.subscription.repository.SubscriptionRepository;
import com.recurringflex.subscription.service.AdminNotificationService;
import com.recurringflex.subscription.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubscriptionApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @MockBean
    private UserClient userClient;

    @MockBean
    private PaymentClient paymentClient;

    @MockBean
    private EmailService emailService;

    @MockBean
    private AdminNotificationService adminNotificationService;

    @BeforeEach
    void stubRemoteServices() {
        when(userClient.getUserById(42L)).thenReturn(Map.of("id", 42, "username", "alice"));
        when(paymentClient.chargePayment(any())).thenReturn(Map.of("status", "SUCCESS"));
    }

    @Test
    void activationAndOwnSubscriptionListingWorkEndToEnd() throws Exception {
        Plan plan = planRepository.findByIsActiveTrue().get(0);
        String token = token(42L, "USER");

        mockMvc.perform(post("/api/subscriptions/activate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", 42, "planId", plan.getId(), "autoRenew", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.autoRenew").value(true));

        mockMvc.perform(get("/api/subscriptions/user/42").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    void userCannotReadAnotherUsersSubscriptions() throws Exception {
        mockMvc.perform(get("/api/subscriptions/user/43")
                        .header("Authorization", "Bearer " + token(42L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidActivationReturnsStandardizedValidationError() throws Exception {
        mockMvc.perform(post("/api/subscriptions/activate")
                        .header("Authorization", "Bearer " + token(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", 42))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("planId")))
                .andExpect(jsonPath("$.path").value("/api/subscriptions/activate"));
    }

    @Test
    void adminCanPermanentlyDeleteUnusedPlan() throws Exception {
        String planJson = json(Map.of("name", "Temporary Plan", "description", "test", "features", "test",
                "price", 1.99, "billingCycle", "MONTHLY", "durationDays", 30));
        String body = mockMvc.perform(post("/api/plans")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planJson))
                .andReturn().getResponse().getContentAsString();
        long planId = objectMapper.readTree(body).get("id").asLong();

        mockMvc.perform(delete("/api/plans/" + planId + "/delete")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void lifecycleCheckReportsRenewalsAndExpiries() throws Exception {
        Plan plan = planRepository.findByIsActiveTrue().get(0);
        LocalDateTime now = LocalDateTime.now();
        subscriptionRepository.save(new Subscription(42L, plan, SubscriptionStatus.ACTIVE,
                now.minusDays(31), now.minusHours(1), false));
        subscriptionRepository.save(new Subscription(43L, plan, SubscriptionStatus.ACTIVE,
                now.minusDays(29), now.plusHours(2), true));

        mockMvc.perform(post("/api/subscriptions/expire-due")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminders").exists())
                .andExpect(jsonPath("$.emails").exists())
                .andExpect(jsonPath("$.renewed").value(1))
                .andExpect(jsonPath("$.expired").value(1));
    }

    @Test
    void adminCanSendMailFromDashboard() throws Exception {
        mockMvc.perform(post("/api/notifications/send-mail")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("to", "alice@example.com", "subject", "Hello", "body", "Body"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sent").value(true));
        verify(emailService).sendAdminMail(any(MailRequest.class));
    }

    @Test
    void sendingMailRequiresAdminRole() throws Exception {
        mockMvc.perform(post("/api/notifications/send-mail")
                        .header("Authorization", "Bearer " + token(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("to", "alice@example.com", "subject", "Hello", "body", "Body"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanSendInAppNotification() throws Exception {
        when(adminNotificationService.send(anyList(), anyString(), anyString())).thenReturn(2);

        mockMvc.perform(post("/api/notifications/send")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userIds", List.of(42, 43), "title", "Hello", "message", "Body"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2));
        verify(adminNotificationService).send(List.of(42L, 43L), "Hello", "Body");
    }

    @Test
    void sendingNotificationRequiresAdminRole() throws Exception {
        mockMvc.perform(post("/api/notifications/send")
                        .header("Authorization", "Bearer " + token(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userIds", List.of(42), "title", "Hello", "message", "Body"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingPlanWithSubscriptionsIsRejected() throws Exception {
        Plan plan = planRepository.findByIsActiveTrue().get(0);
        subscriptionRepository.save(new Subscription(42L, plan, SubscriptionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1), false));

        mockMvc.perform(delete("/api/plans/" + plan.getId() + "/delete")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("existing subscriptions")));
    }

    @Test
    void planCreationRequiresAdminRole() throws Exception {
        String planJson = json(Map.of("name", "Student Plus", "description", "test", "features", "test",
                "price", 14.99, "billingCycle", "MONTHLY", "durationDays", 30));

        mockMvc.perform(post("/api/plans")
                        .header("Authorization", "Bearer " + token(42L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/plans")
                        .header("Authorization", "Bearer " + token(1L, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Student Plus"));
    }

    private String token(Long userId, String role) {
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
