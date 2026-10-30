package com.recurringflex.subscription.client;

import com.recurringflex.subscription.security.JwtUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignClientConfig implements RequestInterceptor {

    private final JwtUtil jwtUtil;

    public FeignClientConfig(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void apply(RequestTemplate template) {
        template.header("Authorization", "Bearer " + jwtUtil.generateServiceToken());
    }
}