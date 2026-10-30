package com.recurringflex.subscription.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class UserClientFallback implements FallbackFactory<UserClient> {

    private static final Logger log = LoggerFactory.getLogger(UserClientFallback.class);

    @Override
    public UserClient create(Throwable cause) {
        log.error("User service call failed, using fallback", cause);
        return new UserClient() {
            @Override
            public Map<String, Object> getUserById(Long id) {
                return Map.of("id", id, "username", "unknown", "email", "unknown");
            }
        };
    }
}