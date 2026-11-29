package com.tssc.backend.auth;

import java.util.regex.Pattern;

public final class PasswordPolicy {
    private static final Pattern LOWERCASE = Pattern.compile("[a-z]");
    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SYMBOL = Pattern.compile("[^A-Za-z0-9]");

    private PasswordPolicy() {
    }

    public static boolean isValid(String value) {
        return value != null && value.length() >= 12 && value.length() <= 128
                && LOWERCASE.matcher(value).find()
                && UPPERCASE.matcher(value).find()
                && DIGIT.matcher(value).find()
                && SYMBOL.matcher(value).find();
    }
}
