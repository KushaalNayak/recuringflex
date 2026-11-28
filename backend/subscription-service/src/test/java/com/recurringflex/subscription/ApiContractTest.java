package com.recurringflex.subscription;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.recurringflex.subscription.model.BillingCycle;
import com.recurringflex.subscription.model.Plan;
import com.recurringflex.subscription.model.Subscription;
import com.recurringflex.subscription.model.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ApiContractTest {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void planKeepsClientContractFieldNames() throws Exception {
        Plan plan = new Plan("Pro", "Pro plan", "feature-1", new BigDecimal("19.99"), BillingCycle.MONTHLY, 30);
        plan.setId(3L);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(plan));

        assertThat(json.get("id").asLong()).isEqualTo(3L);
        assertThat(json.get("name").asText()).isEqualTo("Pro");
        assertThat(json.get("price").asText()).isEqualTo("19.99");
        assertThat(json.get("billingCycle").asText()).isEqualTo("MONTHLY");
        assertThat(json.get("durationDays").asInt()).isEqualTo(30);
        assertThat(json.get("active").asBoolean()).isTrue();
    }

    @Test
    void subscriptionKeepsClientContractFieldNames() throws Exception {
        Plan plan = new Plan("Pro", "Pro plan", "feature-1", new BigDecimal("19.99"), BillingCycle.MONTHLY, 30);
        plan.setId(3L);
        Subscription subscription = new Subscription(9L, plan, SubscriptionStatus.ACTIVE,
                LocalDateTime.of(2026, 11, 28, 10, 0),
                LocalDateTime.of(2026, 12, 28, 10, 0), true);
        subscription.setId(11L);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(subscription));

        assertThat(json.get("id").asLong()).isEqualTo(11L);
        assertThat(json.get("userId").asLong()).isEqualTo(9L);
        assertThat(json.get("plan").get("id").asLong()).isEqualTo(3L);
        assertThat(json.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(json.get("autoRenew").asBoolean()).isTrue();
        assertThat(json.has("startDate")).isTrue();
        assertThat(json.has("endDate")).isTrue();
    }
}
