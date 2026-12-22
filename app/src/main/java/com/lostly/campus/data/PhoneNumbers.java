package com.lostly.campus.data;

/**
 * Turns a typed phone number into the stored form "+<country code><number>" (what wa.me links need), or rejects it.
 * Plain Java, so it runs in unit tests. The pattern is the same one firestore.rules checks for contactWhatsapp.
 */
public final class PhoneNumbers {
    /** Same as the rules: a plus, no leading zero, 8 to 15 digits in all. */
    static final String STORED = "^\\+[1-9][0-9]{7,14}$";

    private PhoneNumbers() { }

    /**
     * Removes spaces, dashes, dots and brackets; "00" at the start becomes "+"; a Turkish mobile number written
     * locally ("05xx xxx xx xx" or "5xx xxx xx xx") gets +90. Returns null when the result is not a valid number.
     */
    public static String normalize(String typed) {
        if (typed == null) return null;
        String number = typed.replaceAll("[\\s\\-.()]", "");
        if (number.startsWith("00")) number = "+" + number.substring(2);
        else if (number.matches("05[0-9]{9}")) number = "+9" + number;
        else if (number.matches("5[0-9]{9}")) number = "+90" + number;
        else if (!number.startsWith("+")) number = "+" + number;
        return number.matches(STORED) ? number : null;
    }
}
