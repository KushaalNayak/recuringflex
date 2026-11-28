package com.recurringflex.user.controller;

import com.recurringflex.user.model.AuthRequest;
import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.model.User;
import com.recurringflex.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController controller;

    @Test
    void registerReturnsOkWithAuthResponse() {
        AuthRequest request = new AuthRequest();
        AuthResponse response = new AuthResponse("jwt", user(), "Registration successful");
        when(userService.register(request)).thenReturn(response);

        ResponseEntity<?> result = controller.register(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isSameAs(response);
    }

    @Test
    void registerReturnsBadRequestWithErrorMessage() {
        AuthRequest request = new AuthRequest();
        when(userService.register(request)).thenThrow(new RuntimeException("Username already taken"));

        ResponseEntity<?> result = controller.register(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isEqualTo(Map.of("error", "Username already taken"));
    }

    @Test
    void loginReturnsUnauthorizedOnInvalidCredentials() {
        AuthRequest request = new AuthRequest();
        when(userService.login(request)).thenThrow(new RuntimeException("Invalid credentials"));

        ResponseEntity<?> result = controller.login(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(result.getBody()).isEqualTo(Map.of("error", "Invalid credentials"));
    }

    @Test
    void getAllUsersDelegatesToService() {
        when(userService.getAllUsers()).thenReturn(List.of());

        assertThat(controller.getAllUsers().getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(userService).getAllUsers();
    }

    @Test
    void getUserByIdReturnsNotFoundForUnknownId() {
        when(userService.getUserById(99L)).thenThrow(new RuntimeException("User not found"));

        ResponseEntity<?> result = controller.getUserById(99L);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void healthReportsServiceUp() {
        assertThat(controller.health().getBody())
                .containsEntry("status", "UP")
                .containsEntry("service", "user-service");
    }

    private User user() {
        User user = new User("alice", "alice@example.com", "encoded", "USER");
        user.setId(1L);
        return user;
    }
}
