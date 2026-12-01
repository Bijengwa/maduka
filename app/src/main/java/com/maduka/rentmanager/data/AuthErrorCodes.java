package com.maduka.rentmanager.data;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.database.DatabaseError;
import com.maduka.rentmanager.R;

import java.util.Locale;

/** Stable codes passed through {@link FirebaseManager.Callback#onError(String)} so the UI can
 * show a localized message instead of Firebase's raw English exception text. */
public final class AuthErrorCodes {
    public static final String IDENTIFIER_UNKNOWN = "identifier_unknown";
    public static final String WRONG_PASSWORD = "wrong_password";
    public static final String USER_NOT_FOUND = "user_not_found";
    public static final String USER_DISABLED = "user_disabled";
    public static final String INVALID_EMAIL = "invalid_email";
    public static final String TOO_MANY_REQUESTS = "too_many_requests";
    public static final String NETWORK = "network";
    public static final String REQUIRES_RECENT_LOGIN = "requires_recent_login";
    public static final String NOT_SIGNED_IN = "not_signed_in";
    public static final String GENERIC = "generic";

    private AuthErrorCodes() {}

    public static String from(Throwable error) {
        if (error instanceof FirebaseAuthException) {
            String mapped = fromAuthCode(((FirebaseAuthException) error).getErrorCode());
            if (!GENERIC.equals(mapped)) return mapped;
        }
        return fromMessage(error == null ? null : error.getMessage());
    }

    public static String fromDatabase(DatabaseError error) {
        if (error == null) return GENERIC;
        int code = error.getCode();
        if (code == DatabaseError.DISCONNECTED
                || code == DatabaseError.UNAVAILABLE
                || code == DatabaseError.NETWORK_ERROR) {
            return NETWORK;
        }
        return fromMessage(error.getMessage());
    }

    public static String fromAuthCode(String code) {
        if (code == null) return GENERIC;
        switch (code) {
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
                return WRONG_PASSWORD;
            case "ERROR_USER_NOT_FOUND":
                return USER_NOT_FOUND;
            case "ERROR_USER_DISABLED":
                return USER_DISABLED;
            case "ERROR_INVALID_EMAIL":
                return INVALID_EMAIL;
            case "ERROR_TOO_MANY_REQUESTS":
                return TOO_MANY_REQUESTS;
            case "ERROR_NETWORK_REQUEST_FAILED":
                return NETWORK;
            case "ERROR_REQUIRES_RECENT_LOGIN":
                return REQUIRES_RECENT_LOGIN;
            default:
                return GENERIC;
        }
    }

    public static String fromMessage(String message) {
        if (message == null || message.isEmpty()) return GENERIC;
        String lower = message.toLowerCase(Locale.US);
        if (lower.contains("network") || lower.contains("offline")
                || lower.contains("unable to resolve") || lower.contains("timeout")
                || lower.contains("failed to connect")) {
            return NETWORK;
        }
        if (lower.contains("too many") || lower.contains("unusual activity")) {
            return TOO_MANY_REQUESTS;
        }
        if (lower.contains("password is invalid") || lower.contains("wrong password")
                || lower.contains("credential is incorrect") || lower.contains("invalid credential")) {
            return WRONG_PASSWORD;
        }
        if (lower.contains("no user record") || lower.contains("user not found")
                || lower.contains("there is no user")) {
            return USER_NOT_FOUND;
        }
        if (lower.contains("disabled")) return USER_DISABLED;
        if (lower.contains("recent login") || lower.contains("requires recent")) {
            return REQUIRES_RECENT_LOGIN;
        }
        if (IDENTIFIER_UNKNOWN.equals(message) || WRONG_PASSWORD.equals(message)
                || USER_NOT_FOUND.equals(message) || USER_DISABLED.equals(message)
                || INVALID_EMAIL.equals(message) || TOO_MANY_REQUESTS.equals(message)
                || NETWORK.equals(message) || REQUIRES_RECENT_LOGIN.equals(message)
                || NOT_SIGNED_IN.equals(message) || GENERIC.equals(message)) {
            return message;
        }
        return GENERIC;
    }

    public static int messageRes(String code) {
        if (code == null) return R.string.login_error_generic;
        switch (code) {
            case IDENTIFIER_UNKNOWN:
            case USER_NOT_FOUND:
                return R.string.login_error_not_found;
            case WRONG_PASSWORD:
                return R.string.login_error_wrong_password;
            case USER_DISABLED:
                return R.string.login_error_disabled;
            case INVALID_EMAIL:
                return R.string.login_error_invalid_email;
            case TOO_MANY_REQUESTS:
                return R.string.login_error_too_many;
            case NETWORK:
                return R.string.login_error_network;
            case REQUIRES_RECENT_LOGIN:
                return R.string.login_error_recent;
            case NOT_SIGNED_IN:
                return R.string.login_error_not_signed_in;
            default:
                return R.string.login_error_generic;
        }
    }
}
