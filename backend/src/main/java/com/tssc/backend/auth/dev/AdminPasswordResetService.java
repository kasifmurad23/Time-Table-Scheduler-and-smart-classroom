package com.tssc.backend.auth.dev;

import com.tssc.backend.auth.PasswordPolicy;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.entity.RefreshToken;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.repository.RefreshTokenRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Profile("dev")
@ConditionalOnProperty(name = "app.admin-password-reset.enabled", havingValue = "true")
public class AdminPasswordResetService {
    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;

    public AdminPasswordResetService(
            AppUserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public int resetPassword(String email, String newPassword) {
        if (email == null || email.isBlank()) {
            throw new IllegalStateException("Admin password reset requires APP_ADMIN_PASSWORD_RESET_EMAIL.");
        }
        if (!PasswordPolicy.isValid(newPassword)) {
            throw new IllegalArgumentException(
                    "APP_ADMIN_PASSWORD_RESET_PASSWORD must be 12-128 characters and include uppercase, lowercase, a number, and a symbol.");
        }

        long adminCount = users.countByRoleIgnoreCase("ADMIN");
        if (adminCount != 1) {
            throw new IllegalStateException(
                    "Expected exactly one existing ADMIN account; found " + adminCount + ". No changes were made.");
        }

        AppUser admin = users.findByEmailIgnoreCaseForUpdate(email.trim())
                .orElseThrow(() -> new IllegalStateException(
                        "No account matches APP_ADMIN_PASSWORD_RESET_EMAIL. No changes were made."));
        if (!"ADMIN".equalsIgnoreCase(admin.getRole()) || !admin.isEnabled()) {
            throw new IllegalStateException(
                    "The selected account is not an enabled ADMIN account. No changes were made.");
        }

        admin.setPasswordHash(passwordEncoder.encode(newPassword));
        admin.invalidateSessions();
        users.saveAndFlush(admin);

        List<RefreshToken> activeTokens = refreshTokens.findByUserIdAndRevokedAtIsNull(admin.getId());
        activeTokens.forEach(RefreshToken::revoke);
        refreshTokens.saveAll(activeTokens);
        return activeTokens.size();
    }
}
