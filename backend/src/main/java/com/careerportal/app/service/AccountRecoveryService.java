package com.careerportal.app.service;

import com.careerportal.app.model.OneTimeCode;
import com.careerportal.app.model.OneTimeCodePurpose;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.repository.OneTimeCodeRepository;
import com.careerportal.app.repository.RefreshTokenRepository;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
public class AccountRecoveryService {
    private final UserAccountRepository users;
    private final OneTimeCodeRepository codes;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final EmailDeliveryService emailDelivery;
    private final SecureRandom random = new SecureRandom();

    public AccountRecoveryService(
            UserAccountRepository users,
            OneTimeCodeRepository codes,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            EmailDeliveryService emailDelivery
    ) {
        this.users = users;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.emailDelivery = emailDelivery;
    }

    @Transactional
    public void requestCode(String email, OneTimeCodePurpose purpose) {
        users.findByEmailIgnoreCase(email.trim())
                .ifPresent(user -> issueCode(user, purpose));
    }

    @Transactional
    public boolean confirmEmail(String email, String code) {
        UserAccount user = findUser(email);
        OneTimeCode stored = findCode(user, OneTimeCodePurpose.EMAIL_VERIFICATION);
        if (!isMatch(stored, code)) {
            recordFailedAttempt(stored);
            return false;
        }
        stored.invalidate();
        user.setVerified(true);
        return true;
    }

    @Transactional
    public boolean resetPassword(String email, String code, String newPassword) {
        UserAccount user = findUser(email);
        OneTimeCode stored = findCode(user, OneTimeCodePurpose.PASSWORD_RESET);
        if (!isMatch(stored, code)) {
            recordFailedAttempt(stored);
            return false;
        }
        stored.invalidate();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        refreshTokens.findAllByUserIdAndRevokedAtIsNull(user.getId())
                .forEach(token -> token.revoke());
        return true;
    }

    private void issueCode(UserAccount user, OneTimeCodePurpose purpose) {
        Instant now = Instant.now();
        if (codes.countByUserIdAndPurposeAndCreatedAtAfter(
                user.getId(),
                purpose,
                now.minus(1, ChronoUnit.HOURS)
        ) >= 5) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many code requests. Try again later.");
        }
        codes.findAllByUserIdAndPurposeAndConsumedAtIsNull(user.getId(), purpose)
                .forEach(OneTimeCode::invalidate);
        String code = "%06d".formatted(random.nextInt(1_000_000));
        codes.save(new OneTimeCode(
                user,
                purpose,
                passwordEncoder.encode(code),
                now.plus(10, ChronoUnit.MINUTES)
        ));
        emailDelivery.sendCode(
                user.getEmail(),
                code,
                purpose == OneTimeCodePurpose.EMAIL_VERIFICATION
        );
    }

    private UserAccount findUser(String email) {
        return users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired code."));
    }

    private OneTimeCode findCode(UserAccount user, OneTimeCodePurpose purpose) {
        return codes.findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user.getId(), purpose)
                .orElse(null);
    }

    private boolean isMatch(OneTimeCode stored, String code) {
        return stored != null
                && stored.isValidAt(Instant.now())
                && passwordEncoder.matches(code, stored.getCodeHash());
    }

    private void recordFailedAttempt(OneTimeCode stored) {
        if (stored != null && stored.isValidAt(Instant.now())) {
            stored.recordFailedAttempt();
        }
    }
}
