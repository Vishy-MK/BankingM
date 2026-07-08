package com.bankingm.auth.service;

import com.bankingm.auth.AbstractIntegrationTest;
import com.bankingm.auth.api.AuthDtos.LoginRequest;
import com.bankingm.auth.api.AuthDtos.RegisterRequest;
import com.bankingm.auth.api.AuthDtos.TokenPair;
import com.bankingm.auth.domain.Role;
import com.bankingm.auth.security.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthServiceTest extends AbstractIntegrationTest {

    @Autowired
    private AuthService authService;

    @Test
    void refreshTokenRotatesOnEachUse() {
        authService.register(new RegisterRequest("alice@example.com", "password123", Role.CUSTOMER));
        TokenPair loginPair = authService.login(new LoginRequest("alice@example.com", "password123"));

        TokenPair rotated = authService.refresh(loginPair.refreshToken());

        assertThat(rotated.refreshToken()).isNotEqualTo(loginPair.refreshToken());
        // The original token was rotated out; using it again must fail.
        assertThatThrownBy(() -> authService.refresh(loginPair.refreshToken()))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void reusingARotatedOutTokenRevokesTheWholeFamily() {
        authService.register(new RegisterRequest("bob@example.com", "password123", Role.CUSTOMER));
        TokenPair loginPair = authService.login(new LoginRequest("bob@example.com", "password123"));

        TokenPair rotated = authService.refresh(loginPair.refreshToken());

        // Replay the original (now-revoked) token, simulating a stolen token
        // being used after the legitimate client already rotated past it.
        assertThatThrownBy(() -> authService.refresh(loginPair.refreshToken()))
                .isInstanceOf(InvalidCredentialsException.class);

        // The legitimate, newest token in the family must now also be dead.
        assertThatThrownBy(() -> authService.refresh(rotated.refreshToken()))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
