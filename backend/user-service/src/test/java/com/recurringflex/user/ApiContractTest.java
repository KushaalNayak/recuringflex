package com.recurringflex.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.model.User;
import com.recurringflex.user.model.UserResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiContractTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void authResponseKeepsClientContractFieldNames() throws Exception {
        User user = new User("alice", "alice@example.com", "encoded", "USER");
        user.setId(7L);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(new AuthResponse("jwt", user, "Login successful")));

        assertThat(json.has("token")).isTrue();
        assertThat(json.get("userId").asLong()).isEqualTo(7L);
        assertThat(json.get("username").asText()).isEqualTo("alice");
        assertThat(json.get("role").asText()).isEqualTo("USER");
        assertThat(json.get("message").asText()).isEqualTo("Login successful");
    }

    @Test
    void userResponseNeverExposesPassword() throws Exception {
        User user = new User("alice", "alice@example.com", "secret-hash", "ADMIN");
        user.setId(7L);

        JsonNode json = mapper.readTree(mapper.writeValueAsString(new UserResponse(user)));

        assertThat(json.get("id").asLong()).isEqualTo(7L);
        assertThat(json.get("email").asText()).isEqualTo("alice@example.com");
        assertThat(json.has("password")).isFalse();
    }
}
