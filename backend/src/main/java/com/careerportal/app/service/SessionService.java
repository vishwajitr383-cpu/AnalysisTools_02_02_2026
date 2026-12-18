package com.careerportal.app.service;

import com.careerportal.app.dto.SessionResponse;
import com.careerportal.app.model.RefreshToken;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class SessionService {
    private final RefreshTokenRepository refreshTokens;
    private final JwtService jwtService;
    private final long refreshTokenDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public SessionService(
            RefreshTokenRepository refreshTokens,
            JwtService jwtService,
            @Value("${careerportal.jwt.refresh-token-days}") long refreshTokenDays
    ) {
        this.refreshTokens = refreshTokens;
        this.jwtService = jwtService;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public SessionResponse create(UserAccount user) {
        String rawRefreshToken = newRefreshToken();
        refreshTokens.save(new RefreshToken(
                user,
                hash(rawRefreshToken),
                Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS)
        ));
        return SessionResponse.from(
                jwtService.createAccessToken(user),
                rawRefreshToken,
                user
        );
    }

    @Transactional
    public SessionResponse rotate(String rawRefreshToken) {
        RefreshToken current = refreshTokens
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        hash(rawRefreshToken),
                        Instant.now()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Refresh token is invalid or expired."
                ));
        current.revoke();
        return create(current.getUser());
    }

    @Transactional
    public void revoke(String rawRefreshToken) {
        refreshTokens.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                hash(rawRefreshToken),
                Instant.now()
        ).ifPresent(RefreshToken::revoke);
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
