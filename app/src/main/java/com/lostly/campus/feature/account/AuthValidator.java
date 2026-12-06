package com.lostly.campus.feature.account;

import java.util.regex.Pattern;

/** Checks what the user typed on the account screen. Plain Java, so it runs in unit tests. */
public final class AuthValidator {
    public static final int MIN_PASSWORD_LENGTH = 6;

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    public enum Problem { NONE, EMAIL_EMPTY, EMAIL_INVALID, PASSWORD_EMPTY, PASSWORD_TOO_SHORT }

    private AuthValidator() { }

    public static Problem checkEmail(String email) {
        String value = email == null ? "" : email.trim();
        if (value.isEmpty()) return Problem.EMAIL_EMPTY;
        return EMAIL.matcher(value).matches() ? Problem.NONE : Problem.EMAIL_INVALID;
    }

    public static Problem checkPassword(String password) {
        if (password == null || password.isEmpty()) return Problem.PASSWORD_EMPTY;
        return password.length() < MIN_PASSWORD_LENGTH ? Problem.PASSWORD_TOO_SHORT : Problem.NONE;
    }
}
