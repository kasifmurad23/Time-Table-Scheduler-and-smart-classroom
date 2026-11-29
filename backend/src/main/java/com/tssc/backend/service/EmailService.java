package com.tssc.backend.service;

import com.tssc.backend.dto.request.SendEmailRequest;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final String smtpHost;
    private final String smtpUser;
    private final String smtpPass;
    private final String fromEmail;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        @Value("${app.smtp.host:}") String smtpHost,
                        @Value("${app.smtp.user:}") String smtpUser,
                        @Value("${app.smtp.pass:}") String smtpPass,
                        @Value("${app.smtp.from:}") String fromEmail) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.smtpHost = smtpHost;
        this.smtpUser = smtpUser;
        this.smtpPass = smtpPass;
        this.fromEmail = fromEmail;
    }

    public boolean isConfigured() {
        return !smtpHost.isBlank() && !smtpUser.isBlank() && !smtpPass.isBlank()
                && !fromEmail.isBlank() && mailSender != null;
    }

    public String configurationMessage() {
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (smtpHost.isBlank()) missing.add("SMTP_HOST");
        if (smtpUser.isBlank()) missing.add("SMTP_USER");
        if (smtpPass.isBlank()) missing.add("SMTP_PASS");
        if (fromEmail.isBlank()) missing.add("FROM_EMAIL");
        if (mailSender == null) missing.add("SMTP mail sender");
        return missing.isEmpty() ? "SMTP is configured." : "Email delivery is unavailable. Configure " + String.join(", ", missing) + ".";
    }

    public boolean send(SendEmailRequest request) {
        if (request.toEmail() == null || request.toEmail().isBlank() || !isConfigured()) {
            log.warn("Notification email was not sent because recipient or SMTP configuration is missing");
            return false;
        }
        String text = request.bodyText() == null || request.bodyText().isBlank()
                ? (request.bodyHtml() == null ? "" : request.bodyHtml().replace("<br>", "\n").replace("<p>", "").replace("</p>", "\n"))
                : request.bodyText();
        return dispatch(request.toEmail(), request.toName(), request.subject(), text, request.bodyHtml(), "notification");
    }

    private boolean dispatch(String email, String name, String subject, String text, String html, String category) {
        if (!isConfigured()) {
            log.warn("Email delivery unavailable for category={}: {}", category, configurationMessage());
            return false;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail, "TS-SC Administration");
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(text, html == null ? "" : html);
            mailSender.send(message);
            return true;
        } catch (Exception e) {
            log.error("Failed to deliver email category={}", category);
            return false;
        }
    }
}
