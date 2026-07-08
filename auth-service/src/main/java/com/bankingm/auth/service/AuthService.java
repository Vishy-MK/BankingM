package com.bankingm.auth.service;

import com.bankingm.auth.api.AuthDtos.LoginRequest;
import com.bankingm.auth.api.AuthDtos.RegisterRequest;
import com.bankingm.auth.api.AuthDtos.TokenPair;
import com.bankingm.auth.domain.RefreshToken;
import com.bankingm.auth.domain.User;
import com.bankingm.auth.repository.RefreshTokenRepository;
import com.bankingm.auth.repository.UserRepository;
import com.bankingm.auth.security.InvalidCredentialsException;
import com.bankingm.auth.security.JwtService;
import com.bankingm.auth.security.TokenHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Refresh-token rotation with reuse detection: every refresh call issues a
 * brand new token and immediately revokes the one presented (one-time use,
 * chained by {@code familyId}). If a token that was already rotated (i.e.
 * already revoked) is presented again - meaning it was copied/stolen and
 * the legitimate client already moved past it - the entire family is
 * revoked, forcing the user to log in again. A legitimate client only ever
 * has the newest token, so this never fires in normal use.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final long refreshTokenTtlSeconds;

    public AuthService(UserRepository userRepository,
                        RefreshTokenRepository refreshTokenRepository,
                        JwtService jwtService,
                        BCryptPasswordEncoder passwordEncoder,
                        @Value("${bankingm.jwt.refresh-token-ttl-seconds:1209600}") long refreshTokenTtlSeconds) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenTtlSeconds = refreshTokenTtlSeconds;
    }

    @Transactional
    public User register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered: " + request.email());
        }
        User user = new User(request.email(), passwordEncoder.encode(request.password()), request.role());
        return userRepository.save(user);
    }

    @Transactional
    public TokenPair login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        return issueTokenPair(user, UUID.randomUUID());
    }

    @Transactional
    public TokenPair refresh(String rawRefreshToken) {
        String hash = TokenHasher.sha256Hex(rawRefreshToken);
        RefreshToken presented = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new InvalidCredentialsException("Unknown refresh token"));

        if (presented.getRevokedAt() != null) {
            // Reuse of a rotated-out token: treat the whole family as
            // compromised and revoke every active token in it.
            log.warn("Refresh token reuse detected for family={}", presented.getFamilyId());
            refreshTokenRepository.findByFamilyIdAndRevokedAtIsNull(presented.getFamilyId())
                    .forEach(RefreshToken::revoke);
            throw new InvalidCredentialsException("Refresh token reuse detected; all sessions revoked");
        }
        if (presented.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidCredentialsException("Refresh token expired");
        }

        User user = userRepository.findById(presented.getUserId())
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));

        TokenPair newPair = issueTokenPair(user, presented.getFamilyId());
        presented.rotateTo(TokenHasher.sha256Hex(newPair.refreshToken()));
        return newPair;
    }

    private TokenPair issueTokenPair(User user, UUID familyId) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());

        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken refreshToken = new RefreshToken(
                user.getId(), familyId, TokenHasher.sha256Hex(rawRefreshToken),
                Instant.now().plusSeconds(refreshTokenTtlSeconds));
        refreshTokenRepository.save(refreshToken);

        return new TokenPair(accessToken, rawRefreshToken);
    }
}
