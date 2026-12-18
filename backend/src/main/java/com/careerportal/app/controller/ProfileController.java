package com.careerportal.app.controller;

import com.careerportal.app.dto.ProfileRequest;
import com.careerportal.app.dto.ProfileResponse;
import com.careerportal.app.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/profile")
public class ProfileController {
    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public ProfileResponse get(Authentication authentication) {
        return profiles.get(UUID.fromString(authentication.getName()));
    }

    @PutMapping
    public ProfileResponse update(
            Authentication authentication,
            @Valid @RequestBody ProfileRequest request
    ) {
        return profiles.update(UUID.fromString(authentication.getName()), request);
    }
}
