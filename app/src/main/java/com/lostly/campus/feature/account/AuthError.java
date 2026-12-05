package com.lostly.campus.feature.account;

/** Why a Firebase sign-in, registration or reset request failed, grouped into messages a student understands. */
public enum AuthError {
    INVALID_CREDENTIALS, EMAIL_IN_USE, WEAK_PASSWORD, INVALID_EMAIL, ACCOUNT_DISABLED,
    TOO_MANY_REQUESTS, NETWORK, UNKNOWN;

    /** Maps a FirebaseAuthException error code such as "ERROR_WRONG_PASSWORD". */
    public static AuthError fromFirebaseCode(String code) {
        if (code == null) return UNKNOWN;
        switch (code) {
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_USER_NOT_FOUND":
            case "ERROR_INVALID_CREDENTIAL":
                // Firebase's email-enumeration protection reports both as one error; keep them together.
                return INVALID_CREDENTIALS;
            case "ERROR_EMAIL_ALREADY_IN_USE":
                return EMAIL_IN_USE;
            case "ERROR_WEAK_PASSWORD":
                return WEAK_PASSWORD;
            case "ERROR_INVALID_EMAIL":
                return INVALID_EMAIL;
            case "ERROR_USER_DISABLED":
                return ACCOUNT_DISABLED;
            case "ERROR_TOO_MANY_REQUESTS":
                return TOO_MANY_REQUESTS;
            case "ERROR_NETWORK_REQUEST_FAILED":
                return NETWORK;
            default:
                return UNKNOWN;
        }
    }
}
