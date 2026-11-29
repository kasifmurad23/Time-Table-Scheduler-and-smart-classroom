package com.tssc.backend.auth.dev;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.admin-password-reset.enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AdminPasswordResetRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminPasswordResetRunner.class);

    private final AdminPasswordResetService resetService;
    private final String adminEmail;
    private final String newPassword;
    private final boolean campusSeedEnabled;

    public AdminPasswordResetRunner(
            AdminPasswordResetService resetService,
            @Value("${APP_ADMIN_PASSWORD_RESET_EMAIL:}") String adminEmail,
            @Value("${APP_ADMIN_PASSWORD_RESET_PASSWORD:}") String newPassword,
            @Value("${app.seed.campus-demo-data:false}") boolean campusSeedEnabled) {
        this.resetService = resetService;
        this.adminEmail = adminEmail;
        this.newPassword = newPassword;
        this.campusSeedEnabled = campusSeedEnabled;
    }

    @Override
    public void run(String... args) {
        if (campusSeedEnabled) {
            throw new IllegalStateException(
                    "Disable APP_SEED_CAMPUS_DEMO_DATA before running the Admin password reset. No reset was performed.");
        }
        int revokedTokens = resetService.resetPassword(adminEmail, newPassword);
        log.info("Local Admin password reset completed; access sessions invalidated and {} unrevoked refresh tokens revoked.",
                revokedTokens);
    }
}
