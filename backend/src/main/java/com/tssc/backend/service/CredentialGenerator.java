package com.tssc.backend.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class CredentialGenerator {
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!@#$%*-_";
    private static final String TEMPORARY_PASSWORD_CHARS = LOWER + UPPER + DIGITS + SYMBOLS;
    private static final String PASSKEY_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SecureRandom random = new SecureRandom();

    public String temporaryPassword() {
        char[] chars = new char[24];
        chars[0] = pick(LOWER);
        chars[1] = pick(UPPER);
        chars[2] = pick(DIGITS);
        chars[3] = pick(SYMBOLS);
        for (int i = 4; i < chars.length; i++) chars[i] = pick(TEMPORARY_PASSWORD_CHARS);
        shuffle(chars);
        return new String(chars);
    }

    public String sectionPasskey() {
        StringBuilder key = new StringBuilder(19);
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) key.append('-');
            key.append(pick(PASSKEY_CHARS));
        }
        return key.toString();
    }

    private char pick(String alphabet) {
        return alphabet.charAt(random.nextInt(alphabet.length()));
    }

    private void shuffle(char[] chars) {
        for (int i = chars.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char current = chars[i];
            chars[i] = chars[j];
            chars[j] = current;
        }
    }
}
