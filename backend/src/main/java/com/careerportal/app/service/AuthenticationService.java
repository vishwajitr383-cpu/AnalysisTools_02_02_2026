package com.careerportal.app.service;

import com.careerportal.app.dto.LoginRequest;
import com.careerportal.app.dto.RegisterRequest;
import com.careerportal.app.dto.SessionResponse;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.model.UserRole;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthenticationService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessions;

    public AuthenticationService(
            UserAccountRepository users,
            PasswordEncoder passwordEncoder,
            SessionService sessions
    ) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.sessions = sessions;
    }

    @Transactional
    public SessionResponse register(RegisterRequest request) {
        return register(request, UserRole.CANDIDATE);
    }

    @Transactional
    public SessionResponse registerRecruiter(RegisterRequest request) {
        return register(request, UserRole.RECRUITER);
    }

    private SessionResponse register(RegisterRequest request, UserRole role) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        UserAccount user = new UserAccount(
                email,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                request.phone() == null || request.phone().isBlank()
                        ? null
                        : request.phone().trim()
        );
        user.setRole(role);
        user = users.save(user);
        return sessions.create(user);
    }

    @Transactional
    public SessionResponse login(LoginRequest request) {
        UserAccount user = users.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(this::invalidCredentials);
        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return sessions.create(user);
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
