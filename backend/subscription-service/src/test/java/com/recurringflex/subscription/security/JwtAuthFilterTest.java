package com.recurringflex.subscription.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private JwtAuthFilter filter;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validTokenSetsPrincipalAndRole() throws Exception {
        Claims claims = Jwts.claims().setSubject("42");
        claims.put("role", "ADMIN");
        when(jwtUtil.validateToken("jwt")).thenReturn(true);
        when(jwtUtil.getClaims("jwt")).thenReturn(claims);

        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request("Bearer jwt"), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("42");
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .extracting("authority").containsExactly("ROLE_ADMIN");
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void requestWithoutAuthorizationHeaderPassesUnauthenticated() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request(null), new MockHttpServletResponse(), chain);

        verifyNoInteractions(jwtUtil);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    private MockHttpServletRequest request(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/subscriptions");
        request.setServletPath("/api/subscriptions");
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return request;
    }
}
