package com.sunny.trading.config;

import com.sunny.trading.domain.UserAccount;
import com.sunny.trading.domain.UserRole;
import com.sunny.trading.repository.UserAccountRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class BootstrapAdminConfig {

    @Bean
    public ApplicationRunner bootstrapAdmin(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${trading.bootstrap.admin.user-id:admin}") String adminUserId,
            @Value("${trading.bootstrap.admin.email:admin@trading.local}") String adminEmail,
            @Value("${trading.bootstrap.admin.password:admin12345}") String adminPassword
    ) {
        return args -> {
            if (!userAccountRepository.existsById(adminUserId)) {
                userAccountRepository.save(new UserAccount(
                        adminUserId,
                        adminEmail,
                        "Bootstrap Admin",
                        passwordEncoder.encode(adminPassword),
                        UserRole.ADMIN
                ));
            }
        };
    }
}
