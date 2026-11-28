package com.recurringflex.user.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
public class GoogleOAuthFallbackController {

    @Value("${app.frontend.base-url}")
    private String frontendBaseUrl;

    @GetMapping("/oauth2/authorization/google")
    public void redirectToLogin(HttpServletResponse response) throws IOException {
        String separator = frontendBaseUrl.contains("?") ? "&" : "?";
        response.sendRedirect(frontendBaseUrl + "/login" + separator + "error=google_auth_not_configured");
    }
}
