package com.careerportal.app.controller;

import com.careerportal.app.dto.CodeConfirmationRequest;
import com.careerportal.app.dto.EmailRequest;
import com.careerportal.app.dto.PasswordResetRequest;
import com.careerportal.app.model.OneTimeCodePurpose;
import com.careerportal.app.service.AccountRecoveryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AccountRecoveryController {
    private final AccountRecoveryService recovery;

    public AccountRecoveryController(AccountRecoveryService recovery) {
        this.recovery = recovery;
    }

    @PostMapping("/verification/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> requestVerification(@Valid @RequestBody EmailRequest request) {
        recovery.requestCode(request.email(), OneTimeCodePurpose.EMAIL_VERIFICATION);
        return Map.of("message", "If the account exists, a verification code has been sent.");
    }

    @PostMapping("/verification/confirm")
    public Map<String, String> confirmVerification(@Valid @RequestBody CodeConfirmationRequest request) {
        if (!recovery.confirmEmail(request.email(), request.code())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired code.");
        }
        return Map.of("message", "Email address verified.");
    }

    @PostMapping("/password/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> requestPasswordReset(@Valid @RequestBody EmailRequest request) {
        recovery.requestCode(request.email(), OneTimeCodePurpose.PASSWORD_RESET);
        return Map.of("message", "If the account exists, a password reset code has been sent.");
    }

    @PostMapping("/password/reset")
    public Map<String, String> resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        if (!recovery.resetPassword(request.email(), request.code(), request.newPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired code.");
        }
        return Map.of("message", "Password reset successfully.");
    }
}
