package com.lostly.campus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Checks PhoneNumbers.normalize against the formats students type and the pattern in firestore.rules. */
public class PhoneNumbersTest {
    private static final String TURKISH = "+905321234567";

    @Test public void turkishLocalWithSpaces() {
        assertEquals(TURKISH, PhoneNumbers.normalize("0532 123 45 67"));
    }

    @Test public void turkishLocalWithBracketsAndDashes() {
        assertEquals(TURKISH, PhoneNumbers.normalize("(0532) 123-45-67"));
    }

    @Test public void internationalWithPlus() {
        assertEquals(TURKISH, PhoneNumbers.normalize("+90 532 123 45 67"));
    }

    @Test public void countryCodeWithoutPlus() {
        assertEquals(TURKISH, PhoneNumbers.normalize("905321234567"));
    }

    @Test public void doubleZeroBecomesPlus() {
        assertEquals(TURKISH, PhoneNumbers.normalize("00905321234567"));
    }

    @Test public void turkishMobileWithoutZero() {
        assertEquals(TURKISH, PhoneNumbers.normalize("5321234567"));
    }

    @Test public void otherCountries() {
        assertEquals("+963944123456", PhoneNumbers.normalize("+963 944 123 456"));
        assertEquals("+905321234567", PhoneNumbers.normalize(" 0532.123.45.67 "));
    }

    @Test public void lettersAreRejected() {
        assertNull(PhoneNumbers.normalize("0532 ABC 45 67"));
        assertNull(PhoneNumbers.normalize("call me"));
        assertNull(PhoneNumbers.normalize("+90 532 123 45 6ş"));
    }

    @Test public void tooShortIsRejected() {
        assertNull(PhoneNumbers.normalize("0532"));
        assertNull(PhoneNumbers.normalize("+1234567"));
    }

    @Test public void tooLongIsRejected() {
        assertNull(PhoneNumbers.normalize("+1234567890123456"));
        assertEquals("+123456789012345", PhoneNumbers.normalize("+123456789012345"));
    }

    @Test public void localNumberThatIsNotATurkishMobileIsRejected() {
        assertNull(PhoneNumbers.normalize("0212 123 45 67"));
    }

    @Test public void nullEmptyAndSpacesAreRejected() {
        assertNull(PhoneNumbers.normalize(null));
        assertNull(PhoneNumbers.normalize(""));
        assertNull(PhoneNumbers.normalize("    "));
        assertNull(PhoneNumbers.normalize("+"));
    }
}
