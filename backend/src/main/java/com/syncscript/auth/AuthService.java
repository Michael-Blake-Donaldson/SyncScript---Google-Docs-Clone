package com.syncscript.auth;

import com.syncscript.auth.AuthDtos.AuthResponse;
import com.syncscript.auth.AuthDtos.LoginRequest;
import com.syncscript.auth.AuthDtos.RegisterRequest;
import com.syncscript.common.audit.AuditService;
import com.syncscript.common.security.JwtService;
import com.syncscript.users.GlobalRole;
import com.syncscript.users.User;
import com.syncscript.users.UserRepository;
import io.jsonwebtoken.Claims;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.email().toLowerCase()).isPresent()) {
            throw new IllegalArgumentException("Email already in use");
        }
        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setGlobalRole(GlobalRole.USER);
        userRepository.save(user);
        auditService.record(user.getId(), "REGISTER", "USER", user.getId(), Map.of("email", user.getEmail()));
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenRaw) {
        Claims claims = jwtService.parseToken(refreshTokenRaw);
        if (!"refresh".equals(claims.get("typ", String.class))) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String hashed = hash(refreshTokenRaw);
        RefreshToken token = refreshTokenRepository.findByTokenHashAndRevokedFalse(hashed)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token revoked or missing"));
        if (token.getExpiresAt().isBefore(Instant.now())) {
            token.setRevoked(true);
            throw new IllegalArgumentException("Refresh token expired");
        }

        User user = userRepository.findById(UUID.fromString(claims.getSubject()))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        token.setRevoked(true);
        return issueTokens(user);
    }

    @Transactional
    public void logout(UUID userId) {
        refreshTokenRepository.findByUserIdAndRevokedFalse(userId).forEach(token -> token.setRevoked(true));
        auditService.record(userId, "LOGOUT", "USER", userId, Map.of());
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getGlobalRole());
        String refreshToken = jwtService.generateRefreshToken(user.getId());

        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(hash(refreshToken));
        entity.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        entity.setRevoked(false);
        refreshTokenRepository.save(entity);

        return new AuthResponse(accessToken, refreshToken, "Bearer", 900);
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Could not hash token", ex);
        }
    }
}
