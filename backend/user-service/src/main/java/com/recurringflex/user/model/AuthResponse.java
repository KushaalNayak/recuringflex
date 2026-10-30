package com.recurringflex.user.model;

import java.time.LocalDateTime;

public class AuthResponse {
    private String token;
    private Long userId;
    private String username;
    private String role;
    private String message;

    public AuthResponse() {}

    public AuthResponse(String token, User user, String message) {
        this.token = token;
        this.userId = user.getId();
        this.username = user.getUsername();
        this.role = user.getRole();
        this.message = message;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}