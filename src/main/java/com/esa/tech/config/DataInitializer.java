package com.esa.tech.config;

import com.esa.tech.model.User;
import com.esa.tech.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        initializeAdminUser();
        initializeTestUser();
    }

    private void initializeAdminUser() {
        if (userRepository.findByEmail("admin@football.com").isEmpty()) {
            User admin = User.builder()
                    .name("Admin User")
                    .email("admin@football.com")
                    .password(passwordEncoder.encode("admin123"))
                    .role(com.esa.tech.model.Role.ADMIN)
                    .build();

            userRepository.save(admin);
            System.out.println("Created admin user: admin@football.com / admin123");
        }
    }

    private void initializeTestUser() {
        if (userRepository.findByEmail("user@football.com").isEmpty()) {
            User user = User.builder()
                    .name("Test User")
                    .email("user@football.com")
                    .password(passwordEncoder.encode("user123"))
                    .role(com.esa.tech.model.Role.USER)
                    .build();

            userRepository.save(user);
            System.out.println("Created test user: user@football.com / user123");
        }
    }
}