package com.recurringflex.user.security;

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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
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
    void validBearerTokenPopulatesSecurityContext() throws Exception {
        Claims claims = Jwts.claims().setSubject("42");
        claims.put("role", "ADMIN");
        claims.put("username", "alice");
        when(jwtUtil.validateToken("jwt")).thenReturn(true);
        when(jwtUtil.getClaims("jwt")).thenReturn(claims);

        MockHttpServletRequest request = request("/api/users", "Bearer jwt");
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo("42");
        assertThat(auth.getCredentials()).isEqualTo("alice");
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void invalidTokenDoesNotAuthenticateButContinuesChain() throws Exception {
        when(jwtUtil.validateToken("broken")).thenReturn(false);

        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request("/api/users", "Bearer broken"), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verify(jwtUtil).validateToken("broken");
    }

    @Test
    void publicAuthPathSkipsTokenValidation() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request("/api/auth/login", "Bearer broken"), new MockHttpServletResponse(), chain);

        verifyNoInteractions(jwtUtil);
        assertThat(chain.getRequest()).isNotNull();
    }

    private MockHttpServletRequest request(String path, String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setServletPath(path);
        request.addHeader("Authorization", authorization);
        return request;
    }
}
