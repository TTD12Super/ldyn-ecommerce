package com.ldyn.identity.domain;

public final class PasswordPolicy {
    private PasswordPolicy() { }

    public static boolean accepts(String password) {
        if (password == null || password.length() > 256) return false;
        int length = password.codePointCount(0, password.length());
        return length >= 15 && length <= 128;
    }
}
