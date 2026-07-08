package com.bankingm.auth.api;

import com.bankingm.auth.api.AuthDtos.LoginRequest;
import com.bankingm.auth.api.AuthDtos.RefreshRequest;
import com.bankingm.auth.api.AuthDtos.RegisterRequest;
import com.bankingm.auth.api.AuthDtos.TokenPair;
import com.bankingm.auth.security.RateLimiter;
import com.bankingm.auth.security.TooManyRequestsException;
import com.bankingm.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RateLimiter rateLimiter;

    public AuthController(AuthService authService, RateLimiter rateLimiter) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
    }

    @PostMapping("/login")
    public TokenPair login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        guardRateLimit("login:" + request.email());
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenPair refresh(@Valid @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
        guardRateLimit("refresh:" + httpRequest.getRemoteAddr());
        return authService.refresh(request.refreshToken());
    }

    private void guardRateLimit(String key) {
        if (!rateLimiter.tryAcquire(key)) {
            throw new TooManyRequestsException("Too many attempts, try again later");
        }
    }
}
