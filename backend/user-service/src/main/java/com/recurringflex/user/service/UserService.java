package com.recurringflex.user.service;

import com.recurringflex.user.model.AuthRequest;
import com.recurringflex.user.model.AuthResponse;
import com.recurringflex.user.model.User;
import com.recurringflex.user.model.UserResponse;
import com.recurringflex.user.repository.UserRepository;
import com.recurringflex.user.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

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
        String role = request.getRole() != null && !request.getRole().isBlank()
                ? request.getRole().toUpperCase() : "ADMIN";
        User user = createUser(request, role);
        return issueResponse(user, "Registration successful");
    }

    public UserResponse createUser(AuthRequest request) {
        String role = request.getRole() != null && !request.getRole().isBlank()
                ? request.getRole().toUpperCase() : "ADMIN";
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

    public AuthResponse loginWithGoogle(String googleId, String email, String name, String pictureUrl) {
        if (googleId == null || googleId.isBlank()) {
            throw new RuntimeException("Google account id is required");
        }
        if (email == null || email.isBlank()) {
            throw new RuntimeException("Google account email is required");
        }

        String normalizedEmail = email.trim().toLowerCase();
        Optional<User> existing = userRepository.findByGoogleId(googleId);
        if (existing.isEmpty()) {
            existing = userRepository.findByEmail(normalizedEmail);
        }

        User user;
        if (existing.isPresent()) {
            user = existing.get();
            user.setGoogleId(googleId);
            user.setProvider("GOOGLE");
            user.setRole("ADMIN");
            if (pictureUrl != null && !pictureUrl.isBlank()) {
                user.setPictureUrl(pictureUrl);
            }
        } else {
            String username = uniqueUsername(name, normalizedEmail);
            String randomPassword = passwordEncoder.encode(UUID.randomUUID().toString());
            user = new User(username, normalizedEmail, randomPassword, "ADMIN");
            user.setGoogleId(googleId);
            user.setProvider("GOOGLE");
            user.setPictureUrl(pictureUrl);
        }

        user = userRepository.save(user);
        return issueResponse(user, "Google login successful");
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

    private String uniqueUsername(String name, String email) {
        String base = name == null || name.isBlank() ? email : name.trim();
        if (name == null || name.isBlank()) {
            int separator = email.indexOf('@');
            base = separator > 0 ? email.substring(0, separator) : "user";
        }
        base = base.toLowerCase().replaceAll("[^a-z0-9._-]", "_");
        if (base.length() < 3) base = "user" + base;
        if (base.length() > 40) base = base.substring(0, 40);

        String candidate = base;
        int suffix = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = base + suffix++;
        }
        return candidate;
    }

    private AuthResponse issueResponse(User user, String message) {
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new AuthResponse(token, user, message);
    }
}
