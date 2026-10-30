package com.recurringflex.user.service;

import com.recurringflex.user.model.AuthRequest;
import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.model.User;
import com.recurringflex.user.model.UserResponse;
import com.recurringflex.user.repository.UserRepository;
import com.recurringflex.user.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(AuthRequest request) {
        User user = createUser(request, "USER");
        return issueResponse(user, "Registration successful");
    }

    public UserResponse createUser(AuthRequest request) {
        String role = request.getRole() != null && request.getRole().equalsIgnoreCase("ADMIN")
                ? "ADMIN" : "USER";
        return new UserResponse(createUser(request, role));
    }

    public AuthResponse login(AuthRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (request.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        return issueResponse(user, "Login successful");
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return new UserResponse(user);
    }

    public java.util.List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(UserResponse::new).toList();
    }

    private User createUser(AuthRequest request, String role) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new RuntimeException("Username is required");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new RuntimeException("Email is required");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters");
        }

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User(
                username,
                email,
                passwordEncoder.encode(request.getPassword()),
                role
        );
        return userRepository.save(user);
    }

    private AuthResponse issueResponse(User user, String message) {
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new AuthResponse(token, user, message);
    }
}
