package com.recurringflex.user.service;

import com.recurringflex.user.model.User;
import com.recurringflex.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminAccountSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        try {
            if (userRepository.findByUsername("admin").isEmpty()) {
                userRepository.save(new User(
                        "admin",
                        "admin@recurringflex.com",
                        passwordEncoder.encode("admin123"),
                        "ADMIN"
                ));
                System.out.println("Seeded default admin account (admin / admin123)");
            }
        } catch (Exception e) {
            System.err.println("AdminAccountSeeder notice: " + e.getMessage());
        }
    }
}