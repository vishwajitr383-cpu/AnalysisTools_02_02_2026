package com.careerportal.app.controller;

import com.careerportal.app.dto.LoginRequest;
import com.careerportal.app.dto.RefreshRequest;
import com.careerportal.app.dto.RegisterRequest;
import com.careerportal.app.dto.SessionResponse;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.repository.UserAccountRepository;
import com.careerportal.app.service.AuthenticationService;
import com.careerportal.app.service.SessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthenticationService authenticationService;
    private final SessionService sessions;
    private final UserAccountRepository users;

    public AuthController(
            AuthenticationService authenticationService,
            SessionService sessions,
            UserAccountRepository users
    ) {
        this.authenticationService = authenticationService;
        this.sessions = sessions;
        this.users = users;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse register(@Valid @RequestBody RegisterRequest request) {
        return authenticationService.register(request);
    }

    @PostMapping("/register/recruiter")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse registerRecruiter(@Valid @RequestBody RegisterRequest request) {
        return authenticationService.registerRecruiter(request);
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest request) {
        return authenticationService.login(request);
    }

    @PostMapping("/refresh")
    public SessionResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return sessions.rotate(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        sessions.revoke(request.refreshToken());
    }

    @GetMapping("/me")
    public Map<String, Object> currentUser(Authentication authentication) {
        UUID id = UUID.fromString(authentication.getName());
        UserAccount user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "email", user.getEmail(),
                "phone", user.getPhone() == null ? "" : user.getPhone(),
                "role", user.getRole().name(),
                "verified", user.isVerified()
        );
    }
}
