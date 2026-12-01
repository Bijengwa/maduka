package com.maduka.rentmanager.util;

/** Display and dial helpers for tenant phone numbers. Tenants are reached by phone only. */
public final class PhoneFormat {
    private PhoneFormat() {}

    /** National digits with a leading 255 country code when the number is a TZ mobile. */
    public static String e164Digits(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 10 && digits.startsWith("0")) {
            return "255" + digits.substring(1);
        }
        if (digits.length() == 9) {
            return "255" + digits;
        }
        return digits;
    }

    /** "+255 712 345 678" when the number is a Tanzanian mobile; otherwise the trimmed raw value. */
    public static String display(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return "";
        String digits = e164Digits(trimmed);
        if (digits.startsWith("255") && digits.length() == 12) {
            return "+255 " + digits.substring(3, 6) + " " + digits.substring(6, 9) + " " + digits.substring(9);
        }
        return trimmed;
    }
}
