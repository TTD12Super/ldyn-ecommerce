package com.ldyn.identity.domain;

public final class PasswordPolicy {
    public static final String INVALID_MESSAGE =
            "Password must be 8 to 128 characters and include at least one number and one special character";

    private PasswordPolicy() { }

    public static boolean accepts(String password) {
        if (password == null || password.length() > 256) return false;
        int length = password.codePointCount(0, password.length());
        if (length < 8 || length > 128) return false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (int offset = 0; offset < password.length();) {
            int codePoint = password.codePointAt(offset);
            hasDigit |= Character.isDigit(codePoint);
            hasSpecial |= !Character.isLetterOrDigit(codePoint) && !Character.isWhitespace(codePoint);
            offset += Character.charCount(codePoint);
        }
        return hasDigit && hasSpecial;
    }
}
