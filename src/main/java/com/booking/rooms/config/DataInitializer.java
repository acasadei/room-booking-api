package com.booking.rooms.config;

import com.booking.rooms.domain.AppUser;
import com.booking.rooms.domain.AppUserRepository;
import com.booking.rooms.domain.Role;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner seedUsers(
        AppUserRepository userRepository,
        PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (userRepository.findByUsername("admin").isEmpty()) {
                userRepository.save(new AppUser(
                    "admin",
                    passwordEncoder.encode("Admin1234!"),
                    Role.ROLE_ADMIN
                ));
            }
            if (userRepository.findByUsername("user").isEmpty()) {
                userRepository.save(new AppUser(
                    "user",
                    passwordEncoder.encode("User1234!"),
                    Role.ROLE_USER
                ));
            }
        };
    }
}