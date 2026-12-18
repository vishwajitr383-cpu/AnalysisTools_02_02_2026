package com.careerportal.app.config;

import com.careerportal.app.model.UserAccount;
import com.careerportal.app.model.UserRole;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminAccountInitializer implements ApplicationRunner {
    private final Environment environment;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountInitializer(
            Environment environment,
            UserAccountRepository users,
            PasswordEncoder passwordEncoder
    ) {
        this.environment = environment;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = environment.getProperty("ADMIN_EMAIL");
        String password = environment.getProperty("ADMIN_PASSWORD");
        if ((email == null || email.isBlank()) && (password == null || password.isBlank())) {
            return;
        }
        if (email == null || email.isBlank() || password == null || password.length() < 12) {
            throw new IllegalStateException(
                    "Set both ADMIN_EMAIL and an ADMIN_PASSWORD of at least 12 characters to bootstrap an admin."
            );
        }
        var existing = users.findByEmailIgnoreCase(email.trim());
        if (existing.isPresent()) {
            if (existing.get().getRole() != UserRole.ADMIN) {
                throw new IllegalStateException("ADMIN_EMAIL already belongs to a non-admin account.");
            }
            return;
        }
        UserAccount admin = new UserAccount(
                email.trim().toLowerCase(java.util.Locale.ROOT),
                passwordEncoder.encode(password),
                "System Administrator",
                null
        );
        admin.setRole(UserRole.ADMIN);
        admin.setVerified(true);
        users.save(admin);
    }
}
