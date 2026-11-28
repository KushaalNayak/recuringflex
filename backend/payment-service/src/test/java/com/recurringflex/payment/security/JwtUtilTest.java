package com.recurringflex.payment.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "RecurringFlexSuperSecretKeyForJWT2024JwtHmacSha256";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", SECRET);
    }

    @Test
    void acceptsTokenSignedWithSharedSecret() {
        String token = Jwts.builder()
                .setSubject("42")
                .claim("role", "ADMIN")
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.getClaims(token).getSubject()).isEqualTo("42");
        assertThat(jwtUtil.getClaims(token).get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void rejectsExpiredAndMalformedTokens() {
        String expired = Jwts.builder()
                .setSubject("42")
                .setExpiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        assertThat(jwtUtil.validateToken(expired)).isFalse();
        assertThat(jwtUtil.validateToken("invalid")).isFalse();
    }
}
