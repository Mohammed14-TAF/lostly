package com.lostly.campus.feature.account;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AuthValidatorTest {
    @Test public void emptyEmailIsReported() {
        assertEquals(AuthValidator.Problem.EMAIL_EMPTY, AuthValidator.checkEmail("   "));
        assertEquals(AuthValidator.Problem.EMAIL_EMPTY, AuthValidator.checkEmail(null));
    }

    @Test public void malformedEmailsAreRejected() {
        assertEquals(AuthValidator.Problem.EMAIL_INVALID, AuthValidator.checkEmail("student"));
        assertEquals(AuthValidator.Problem.EMAIL_INVALID, AuthValidator.checkEmail("student@uni"));
        assertEquals(AuthValidator.Problem.EMAIL_INVALID, AuthValidator.checkEmail("student uni@edu.tr"));
    }

    @Test public void normalEmailsAreAccepted() {
        assertEquals(AuthValidator.Problem.NONE, AuthValidator.checkEmail("ali.veli@ogr.uni.edu.tr"));
        assertEquals(AuthValidator.Problem.NONE, AuthValidator.checkEmail("  name+lostly@gmail.com  "));
    }

    @Test public void passwordRules() {
        assertEquals(AuthValidator.Problem.PASSWORD_EMPTY, AuthValidator.checkPassword(""));
        assertEquals(AuthValidator.Problem.PASSWORD_EMPTY, AuthValidator.checkPassword(null));
        assertEquals(AuthValidator.Problem.PASSWORD_TOO_SHORT, AuthValidator.checkPassword("12345"));
        assertEquals(AuthValidator.Problem.NONE, AuthValidator.checkPassword("123456"));
    }

    @Test public void firebaseCodesMapToFriendlyErrors() {
        assertEquals(AuthError.INVALID_CREDENTIALS, AuthError.fromFirebaseCode("ERROR_WRONG_PASSWORD"));
        assertEquals(AuthError.INVALID_CREDENTIALS, AuthError.fromFirebaseCode("ERROR_USER_NOT_FOUND"));
        assertEquals(AuthError.INVALID_CREDENTIALS, AuthError.fromFirebaseCode("ERROR_INVALID_CREDENTIAL"));
        assertEquals(AuthError.EMAIL_IN_USE, AuthError.fromFirebaseCode("ERROR_EMAIL_ALREADY_IN_USE"));
        assertEquals(AuthError.WEAK_PASSWORD, AuthError.fromFirebaseCode("ERROR_WEAK_PASSWORD"));
        assertEquals(AuthError.ACCOUNT_DISABLED, AuthError.fromFirebaseCode("ERROR_USER_DISABLED"));
        assertEquals(AuthError.UNKNOWN, AuthError.fromFirebaseCode("SOMETHING_NEW"));
        assertEquals(AuthError.UNKNOWN, AuthError.fromFirebaseCode(null));
    }
}
