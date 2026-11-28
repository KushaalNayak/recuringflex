package com.recurringflex.user.security;

import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
public class GoogleOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;
    private final String frontendBaseUrl;

    public GoogleOAuth2SuccessHandler(UserService userService,
                                      @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.userService = userService;
        this.frontendBaseUrl = frontendBaseUrl.endsWith("/")
                ? frontendBaseUrl.substring(0, frontendBaseUrl.length() - 1)
                : frontendBaseUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
            response.sendRedirect(frontendBaseUrl + "/login?error=google_auth_failed");
            return;
        }

        Map<String, Object> attributes = oauthToken.getPrincipal().getAttributes();
        String googleId = value(attributes.get("sub"));
        String email = value(attributes.get("email"));
        String name = value(attributes.get("name"));
        String picture = value(attributes.get("picture"));

        AuthResponse auth = userService.loginWithGoogle(googleId, email, name, picture);
        String fragment = "token=" + encode(auth.getToken())
                + "&userId=" + encode(String.valueOf(auth.getUserId()))
                + "&username=" + encode(auth.getUsername())
                + "&role=" + encode(auth.getRole());
        response.sendRedirect(frontendBaseUrl + "/oauth/callback#" + fragment);
    }

    private String value(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
