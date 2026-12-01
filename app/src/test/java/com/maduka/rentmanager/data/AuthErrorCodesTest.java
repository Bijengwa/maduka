package com.maduka.rentmanager.data;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AuthErrorCodesTest {
    @Test
    public void fromAuthCode_mapsFirebaseCodes() {
        assertEquals(AuthErrorCodes.WRONG_PASSWORD, AuthErrorCodes.fromAuthCode("ERROR_WRONG_PASSWORD"));
        assertEquals(AuthErrorCodes.WRONG_PASSWORD, AuthErrorCodes.fromAuthCode("ERROR_INVALID_CREDENTIAL"));
        assertEquals(AuthErrorCodes.USER_NOT_FOUND, AuthErrorCodes.fromAuthCode("ERROR_USER_NOT_FOUND"));
        assertEquals(AuthErrorCodes.TOO_MANY_REQUESTS, AuthErrorCodes.fromAuthCode("ERROR_TOO_MANY_REQUESTS"));
        assertEquals(AuthErrorCodes.NETWORK, AuthErrorCodes.fromAuthCode("ERROR_NETWORK_REQUEST_FAILED"));
        assertEquals(AuthErrorCodes.USER_DISABLED, AuthErrorCodes.fromAuthCode("ERROR_USER_DISABLED"));
        assertEquals(AuthErrorCodes.GENERIC, AuthErrorCodes.fromAuthCode("ERROR_SOMETHING_ELSE"));
    }

    @Test
    public void fromMessage_readsNetworkAndPasswordText() {
        assertEquals(AuthErrorCodes.NETWORK, AuthErrorCodes.fromMessage("A network error (such as timeout) has occurred."));
        assertEquals(AuthErrorCodes.WRONG_PASSWORD, AuthErrorCodes.fromMessage("The password is invalid or the user does not have a password."));
        assertEquals(AuthErrorCodes.USER_NOT_FOUND, AuthErrorCodes.fromMessage("There is no user record corresponding to this identifier."));
        assertEquals(AuthErrorCodes.TOO_MANY_REQUESTS, AuthErrorCodes.fromMessage("We have blocked all requests from this device due to unusual activity."));
        assertEquals(AuthErrorCodes.NETWORK, AuthErrorCodes.fromMessage(AuthErrorCodes.NETWORK));
        assertEquals(AuthErrorCodes.GENERIC, AuthErrorCodes.fromMessage(""));
    }
}
