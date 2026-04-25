package com.luisandro.MeetingScheduler.config;

import com.luisandro.MeetingScheduler.Models.User;
import com.luisandro.MeetingScheduler.Models.UserRole;
import com.luisandro.MeetingScheduler.Repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BootstrapAdminRunner implements ApplicationRunner {

    private final SecurityProperties securityProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (!securityProperties.bootstrapAdminEnabled()
                || userRepository.existsByEmailIgnoreCase(securityProperties.bootstrapAdminEmail())) {
            return;
        }

        User admin = new User();
        admin.setEmail(securityProperties.bootstrapAdminEmail().toLowerCase());
        admin.setFullName("Bootstrap Admin");
        admin.setPasswordHash(passwordEncoder.encode(securityProperties.bootstrapAdminPassword()));
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);
    }
}
