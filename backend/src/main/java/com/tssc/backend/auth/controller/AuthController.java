package com.tssc.backend.auth.controller;

import com.tssc.backend.auth.PasswordPolicy;
import com.tssc.backend.dto.request.LoginRequest;
import com.tssc.backend.dto.request.ProvisionAdminRequest;
import com.tssc.backend.dto.request.ChangePasswordRequest;
import com.tssc.backend.dto.response.AuthResponse;
import com.tssc.backend.dto.response.AuthErrorResponse;
import com.tssc.backend.dto.response.UserResponse;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.RefreshToken;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.RefreshTokenRepository;
import com.tssc.backend.security.LoginAttemptService;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepository users;
    private final RefreshTokenRepository refresh;
    private final PasswordEncoder passwords;
    private final SecretKey key;
    private final LoginAttemptService loginAttempts;
    private final long accessSeconds;
    private final boolean secureCookie;
    private final String provisionSecret;

    public AuthController(AppUserRepository u, RefreshTokenRepository r,
                          PasswordEncoder p, SecretKey k, LoginAttemptService loginAttempts,
                          @Value("${app.jwt.access-seconds:600}") long a,
                          @Value("${app.auth.secure-cookie:true}") boolean c,
                          @Value("${ADMIN_PROVISION_SECRET:}") String provision) {
        users = u;
        refresh = r;
        passwords = p;
        key = k;
        this.loginAttempts = loginAttempts;
        accessSeconds = a;
        secureCookie = c;
        provisionSecret = provision;
    }

    @PostMapping("/login")
    @Transactional
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest in, HttpServletRequest request) {
        String attemptKey = loginKey(in.email(), request.getRemoteAddr());
        if (loginAttempts.isBlocked(attemptKey))
            return ResponseEntity.status(429).body(new AuthErrorResponse("login_rate_limited", "Too many unsuccessful sign-in attempts. Try again in 15 minutes."));
        AppUser user = users.findByEmailIgnoreCaseForUpdate(in.email()).orElse(null);
        if (user == null || !user.isEnabled() || !passwords.matches(in.password(), user.getPasswordHash())) {
            loginAttempts.recordFailure(attemptKey);
            return ResponseEntity.status(401).body(new AuthErrorResponse("invalid_credentials", "Invalid email or password"));
        }
        if (user.isMustChangePassword() && user.isTemporaryPasswordUsed()) {
            loginAttempts.recordFailure(attemptKey);
            return ResponseEntity.status(401).body(new AuthErrorResponse("invalid_credentials", "Invalid email or password"));
        }
        if (user.isMustChangePassword()) {
            user.setTemporaryPasswordUsed(true);
            users.save(user);
        }
        loginAttempts.recordSuccess(attemptKey);
        return issue(user);
    }

    @PostMapping("/refresh")
    @Transactional
    public ResponseEntity<?> refresh(@CookieValue(value = "refresh_token", required = false) String raw) {
        if (raw == null) return ResponseEntity.status(401).body(new AuthErrorResponse("invalid_refresh_token", null));
        RefreshToken token = refresh.findByTokenHash(hash(raw)).orElse(null);
        if (token == null || token.isRevoked() || token.getExpiresAt().isBefore(Instant.now()))
            return ResponseEntity.status(401).body(new AuthErrorResponse("invalid_refresh_token", null));
        token.revoke();
        refresh.save(token);
        return users.findById(token.getUserId()).filter(AppUser::isEnabled).map(this::issue).orElseGet(() -> ResponseEntity.status(401).build());
    }

    @PostMapping("/logout")
    @Transactional
    public ResponseEntity<?> logout(@CookieValue(value = "refresh_token", required = false) String raw) {
        if (raw != null) refresh.findByTokenHash(hash(raw)).ifPresent(t -> {
            t.revoke();
            refresh.save(t);
        });
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", 0).toString()).build();
    }

    @GetMapping("/me")
    public UserResponse me(HttpServletRequest req) {
        return users.findById((String) req.getAttribute("userId")).map(this::toUser).orElseThrow();
    }

    @PostMapping("/change-password")
    @Transactional
    public ResponseEntity<AuthResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                        HttpServletRequest servletRequest) {
        String userId = (String) servletRequest.getAttribute("userId");
        AppUser user = users.findById(userId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is no longer available."));
        if (!"FACULTY".equals(user.getRole()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only faculty accounts can change a faculty password here.");
        String newPassword = request.newPassword();
        if (!PasswordPolicy.isValid(newPassword))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use at least 12 characters with uppercase, lowercase, a number, and a symbol.");
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        if (passwords.matches(newPassword, user.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a password different from your current password.");

        user.setPasswordHash(passwords.encode(newPassword));
        user.setMustChangePassword(false);
        user.setCredentialDeliveryPending(false);
        user.invalidateSessions();
        users.saveAndFlush(user);
        revokeRefreshTokens(user.getId());
        return issue(user);
    }

    @PostMapping("/provision-admin")
    @Transactional
    public ResponseEntity<?> provision(@RequestHeader(value = "X-Provision-Secret", required = false) String supplied, @Valid @RequestBody ProvisionAdminRequest in) {
        if (provisionSecret.isBlank() || !MessageDigest.isEqual(provisionSecret.getBytes(StandardCharsets.UTF_8), Objects.toString(supplied, "").getBytes(StandardCharsets.UTF_8)))
            return ResponseEntity.status(403).body(new AuthErrorResponse("forbidden", null));
        if (users.countByRole("ADMIN") > 0)
            return ResponseEntity.status(409).body(new AuthErrorResponse("admin_already_provisioned", null));
        if (users.findByEmailIgnoreCase(in.email()).isPresent())
            return ResponseEntity.status(409).body(new AuthErrorResponse("email_exists", null));
        users.save(new AppUser(in.email(), passwords.encode(in.password()), "ADMIN"));
        return ResponseEntity.status(201).build();
    }

    private ResponseEntity<AuthResponse> issue(AppUser u) {
        String raw = UUID.randomUUID() + "." + UUID.randomUUID();
        refresh.save(new RefreshToken(hash(raw), u.getId(), Instant.now().plus(Duration.ofDays(30))));
        String access = Jwts.builder().subject(u.getId()).claim("role", u.getRole())
                .claim("auth_version", u.getAuthVersion())
                .claim("must_change_password", u.isMustChangePassword())
                .issuedAt(new Date()).expiration(Date.from(Instant.now().plusSeconds(accessSeconds))).signWith(key).compact();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(raw, 30 * 24 * 3600).toString()).body(new AuthResponse(access, accessSeconds, toUser(u)));
    }

    private ResponseCookie cookie(String value, int age) {
        return ResponseCookie.from("refresh_token", value).httpOnly(true).secure(secureCookie).sameSite(secureCookie ? "None" : "Lax").path("/api/auth").maxAge(age).build();
    }

    private UserResponse toUser(AppUser u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getRole().toLowerCase(Locale.ROOT),
                u.getFacultyId(), u.getSectionId(), u.isMustChangePassword());
    }

    private String loginKey(String email, String remoteAddress) {
        return Objects.toString(remoteAddress, "unknown") + "\u0000"
                + Objects.toString(email, "").trim().toLowerCase(Locale.ROOT);
    }

    private void revokeRefreshTokens(String userId) {
        for (RefreshToken token : refresh.findByUserIdAndRevokedAtIsNull(userId)) {
            token.revoke();
            refresh.save(token);
        }
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
