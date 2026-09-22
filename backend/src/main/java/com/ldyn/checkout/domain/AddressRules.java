package com.ldyn.checkout.domain;

import java.util.regex.Pattern;

public final class AddressRules {
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9._-]{1,32}");
    private static final Pattern PHONE = Pattern.compile("\\+84[0-9]{9,10}");
    private AddressRules() { }

    public static String text(String value, String field, int max) {
        if (value == null || value.codePoints().anyMatch(Character::isISOControl)) throw new AddressFailure("ADDRESS_INVALID");
        String normalized = value.trim().replaceAll("\\s+", " ");
        if (normalized.isBlank() || normalized.length() > max) throw new AddressFailure("ADDRESS_INVALID");
        return normalized;
    }
    public static String code(String value) {
        String normalized = text(value, "code", 32);
        if (!CODE.matcher(normalized).matches()) throw new AddressFailure("ADDRESS_INVALID");
        return normalized;
    }
    public static String phone(String value) {
        String raw = text(value, "phone", 24).replace(" ", "").replace("-", "");
        if (raw.startsWith("0") && raw.length() >= 10) raw = "+84" + raw.substring(1);
        if (!PHONE.matcher(raw).matches()) throw new AddressFailure("ADDRESS_INVALID");
        return raw;
    }
}
