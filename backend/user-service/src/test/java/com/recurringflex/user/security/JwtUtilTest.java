package com.recurringflex.user.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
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
        ReflectionTestUtils.setField(jwtUtil, "jwtExpirationMs", 3_600_000L);
    }

    @Test
    void generatedTokenIsValidAndContainsIdentityClaims() {
        String token = jwtUtil.generateToken(42L, "alice", "ADMIN");

        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.getClaims(token).getSubject()).isEqualTo("42");
        assertThat(jwtUtil.getClaims(token).get("username", String.class)).isEqualTo("alice");
        assertThat(jwtUtil.getClaims(token).get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void invalidAndExpiredTokensAreRejected() {
        String expired = Jwts.builder()
                .setSubject("42")
                .setExpiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(signingKey(), SignatureAlgorithm.HS256)
                .compact();

        assertThat(jwtUtil.validateToken("not-a-jwt")).isFalse();
        assertThat(jwtUtil.validateToken(expired)).isFalse();
    }

    @Test
    void tokenSignedWithDifferentSecretIsRejected() {
        String foreign = Jwts.builder()
                .setSubject("42")
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor("AnotherTotallyDifferentSecretKeyForTests".getBytes(StandardCharsets.UTF_8)),
                        SignatureAlgorithm.HS256)
                .compact();

        assertThat(jwtUtil.validateToken(foreign)).isFalse();
    }

    @Test
    void serviceTokenCarriesInternalServiceMarker() {
        String token = jwtUtil.generateServiceToken();

        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.getClaims(token).getSubject()).isEqualTo("internal-service");
        assertThat(jwtUtil.getClaims(token).get("svc", Boolean.class)).isTrue();
        assertThat(jwtUtil.getClaims(token).get("role", String.class)).isEqualTo("SERVICE");
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }
}
