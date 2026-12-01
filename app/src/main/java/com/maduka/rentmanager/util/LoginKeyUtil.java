package com.maduka.rentmanager.util;

public final class LoginKeyUtil {
    /** Domain used only as a Firebase Auth mailbox. Nothing is delivered there. */
    public static final String SYNTHETIC_EMAIL_DOMAIN = "@maduka.app";

    private LoginKeyUtil() {}

    /**
     * Firebase RTDB keys forbid '.', '#', '$', '/', '[', ']'; '@' is also
     * stripped for key readability even though it's RTDB-legal. Also used to
     * normalize phone numbers (strip spaces/dashes) and usernames/emails
     * (lowercase) so the same identifier always resolves to the same
     * login_index key regardless of how the user typed it.
     */
    /** Firebase Auth needs an email, but people here have none: derive a hidden one from the phone. */
    public static String authEmailFor(String phone) {
        return phone + SYNTHETIC_EMAIL_DOMAIN;
    }

    /** True when Firebase can actually deliver a password-reset message to this address. */
    public static boolean isDeliverableEmail(String email) {
        if (email == null) return false;
        String trimmed = email.trim();
        int at = trimmed.indexOf('@');
        if (at <= 0 || at != trimmed.lastIndexOf('@') || at >= trimmed.length() - 1) return false;
        if (trimmed.indexOf(' ') >= 0) return false;
        return !trimmed.toLowerCase(java.util.Locale.US).endsWith(SYNTHETIC_EMAIL_DOMAIN);
    }

    /** Keeps the domain visible so the person knows which inbox to open. */
    public static String maskEmail(String email) {
        if (email == null) return "";
        int at = email.indexOf('@');
        if (at <= 0) return email;
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.length() <= 2) return local.charAt(0) + "•••" + domain;
        return local.charAt(0) + "•••" + local.charAt(local.length() - 1) + domain;
    }

    public static String sanitize(String rawIdentifier) {
        if (rawIdentifier == null) return "";
        String trimmed = rawIdentifier.trim().toLowerCase(java.util.Locale.US);
        boolean looksLikePhone = trimmed.replaceAll("[^0-9]", "").length() >= 7
                && trimmed.replaceAll("[0-9 +()\\-]", "").isEmpty();
        if (looksLikePhone) {
            String digits = trimmed.replaceAll("[^0-9]", "");
            if (digits.length() == 9) return "255" + digits;
            if (digits.length() == 10 && digits.startsWith("0")) return "255" + digits.substring(1);
            return digits;
        }
        return trimmed.replaceAll("[.#$\\[\\]/@]", "_");
    }
}
