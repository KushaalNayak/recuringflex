package com.recurringflex.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthFilterTest {

    private static final String SECRET = "RecurringFlexSuperSecretKeyForJWT2024JwtHmacSha256";

    private JwtAuthFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthFilter();
        ReflectionTestUtils.setField(filter, "jwtSecret", SECRET);
    }

    @Test
    void publicAuthPathIsForwardedWithoutToken() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange exchange = exchange("/api/auth/login", null);

        filter.filter(exchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isTrue();
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void oauthEndpointsBypassJwt() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange authorizationExchange =
                exchange("/oauth2/authorization/google", null);
        MockServerWebExchange callbackExchange =
                exchange("/login/oauth2/code/google", null);

        filter.filter(authorizationExchange, trackingChain(forwarded)).block();
        filter.filter(callbackExchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isTrue();
        assertThat(authorizationExchange.getResponse().getStatusCode()).isNull();
        assertThat(callbackExchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void errorPathBypassesJwt() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange exchange = exchange("/error", null);

        filter.filter(exchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isTrue();
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void preflightOptionsAreForwardedWithoutToken() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange exchange = exchange(HttpMethod.OPTIONS, "/api/notifications/send", null);

        filter.filter(exchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isTrue();
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void protectedPathWithoutBearerTokenIsRejected() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange exchange = exchange("/api/users", null);

        filter.filter(exchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void malformedBearerTokenIsRejected() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange exchange = exchange("/api/users", "Bearer garbage");

        filter.filter(exchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void validTokenIsForwarded() {
        AtomicBoolean forwarded = new AtomicBoolean(false);
        MockServerWebExchange exchange = exchange("/api/users", "Bearer " + validToken());

        filter.filter(exchange, trackingChain(forwarded)).block();

        assertThat(forwarded).isTrue();
    }

    @Test
    void filterRunsBeforeOtherGatewayFilters() {
        assertThat(filter.getOrder()).isEqualTo(-100);
    }

    private MockServerWebExchange exchange(String path, String authorization) {
        return exchange(HttpMethod.GET, path, authorization);
    }

    private MockServerWebExchange exchange(HttpMethod method, String path, String authorization) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.method(method, path);
        if (authorization != null) {
            builder.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return MockServerWebExchange.from(builder);
    }

    private GatewayFilterChain trackingChain(AtomicBoolean forwarded) {
        return exchange -> {
            forwarded.set(true);
            return Mono.empty();
        };
    }

    private String validToken() {
        return Jwts.builder()
                .setSubject("42")
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }
}
