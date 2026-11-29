package com.tssc.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SendEmailRequest(@Email @NotBlank String toEmail, @NotBlank String toName,
                               @NotBlank String subject, @NotBlank String bodyHtml, String bodyText) {
}
