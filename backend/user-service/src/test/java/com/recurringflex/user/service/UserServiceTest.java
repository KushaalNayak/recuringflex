package com.recurringflex.user.service;

import com.recurringflex.user.model.AuthRequest;
import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.model.User;
import com.recurringflex.user.model.UserResponse;
import com.recurringflex.user.repository.UserRepository;
import com.recurringflex.user.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private UserService userService;

    @Test
    void registerNormalizesInputHashesPasswordAndReturnsToken() {
        AuthRequest request = request("  Alice ", " Alice@Example.COM ", "secret1");
        when(passwordEncoder.encode("secret1")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(7L);
            return user;
        });
        when(jwtUtil.generateToken(7L, "Alice", "USER")).thenReturn("signed-jwt");

        AuthResponse response = userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("Alice");
        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getPassword()).isEqualTo("encoded-password");
        assertThat(saved.getRole()).isEqualTo("USER");
        assertThat(response.getToken()).isEqualTo("signed-jwt");
        assertThat(response.getUserId()).isEqualTo(7L);
        assertThat(response.getUsername()).isEqualTo("Alice");
        assertThat(response.getRole()).isEqualTo("USER");
        assertThat(response.getMessage()).isEqualTo("Registration successful");
    }

    @Test
    void registerRejectsMissingUsernameEmailOrShortPassword() {
        assertThatThrownBy(() -> userService.register(request(" ", "a@b.com", "secret1")))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Username is required");
        assertThatThrownBy(() -> userService.register(request("alice", null, "secret1")))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Email is required");
        assertThatThrownBy(() -> userService.register(request("alice", "a@b.com", "12345")))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Password must be at least 6 characters");
    }

    @Test
    void registerRejectsDuplicateUsernameAndEmail() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);
        assertThatThrownBy(() -> userService.register(request("alice", "a@b.com", "secret1")))
                .hasMessage("Username already taken");

        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);
        assertThatThrownBy(() -> userService.register(request("bob", "taken@example.com", "secret1")))
                .hasMessage("Email already registered");
    }

    @Test
    void createUserMapsAdminRoleAndDefaultsToUser() {
        when(passwordEncoder.encode("secret1")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse admin = userService.createUser(request("admin2", "admin2@example.com", "secret1", "admin"));
        UserResponse normal = userService.createUser(request("bob", "bob@example.com", "secret1", null));

        assertThat(admin.getRole()).isEqualTo("ADMIN");
        assertThat(normal.getRole()).isEqualTo("USER");
        assertThat(admin.getEmail()).isEqualTo("admin2@example.com");
    }

    @Test
    void loginTrimsUsernameAndIssuesTokenForMatchingPassword() {
        User user = user(7L, "alice", "alice@example.com", "encoded-password", "USER");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret1", "encoded-password")).thenReturn(true);
        when(jwtUtil.generateToken(7L, "alice", "USER")).thenReturn("signed-jwt");

        AuthResponse response = userService.login(request("  alice  ", null, "secret1"));

        assertThat(response.getToken()).isEqualTo("signed-jwt");
        assertThat(response.getMessage()).isEqualTo("Login successful");
    }

    @Test
    void loginRejectsUnknownUserAndWrongPassword() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> userService.login(request("ghost", null, "secret1")))
                .hasMessage("User not found");

        when(userRepository.findByUsername("alice"))
                .thenReturn(Optional.of(user(7L, "alice", "a@b.com", "encoded-password", "USER")));
        assertThatThrownBy(() -> userService.login(request("alice", null, "wrong")))
                .hasMessage("Invalid credentials");
    }

    @Test
    void getUserByIdMapsUserAndThrowsWhenMissing() {
        User user = user(7L, "alice", "alice@example.com", "encoded", "ADMIN");
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        UserResponse response = userService.getUserById(7L);

        assertThat(response.getId()).isEqualTo(7L);
        assertThat(response.getUsername()).isEqualTo("alice");
        assertThat(response.getRole()).isEqualTo("ADMIN");
        assertThatThrownBy(() -> userService.getUserById(99L)).hasMessage("User not found");
    }

    @Test
    void getAllUsersMapsEveryUser() {
        when(userRepository.findAll()).thenReturn(List.of(
                user(1L, "alice", "a@b.com", "encoded", "USER"),
                user(2L, "admin", "admin@b.com", "encoded", "ADMIN")));

        assertThat(userService.getAllUsers())
                .extracting(UserResponse::getUsername)
                .containsExactly("alice", "admin");
    }

    private AuthRequest request(String username, String email, String password) {
        return request(username, email, password, null);
    }

    private AuthRequest request(String username, String email, String password, String role) {
        AuthRequest request = new AuthRequest();
        request.setUsername(username);
        request.setEmail(email);
        request.setPassword(password);
        request.setRole(role);
        return request;
    }

    private User user(Long id, String username, String email, String password, String role) {
        User user = new User(username, email, password, role);
        user.setId(id);
        return user;
    }
}
