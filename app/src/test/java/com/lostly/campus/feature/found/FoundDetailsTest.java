package com.lostly.campus.feature.found;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Locale;
import org.junit.Test;

public class FoundDetailsTest {
    private static FoundList.Report report(String title, String description, String category,
                                           String location, String eventDate, String status) {
        return new FoundList.Report("r1", "found", title, description, category, location, eventDate, status, null, null);
    }

    @Test
    public void of_formatsEveryField() {
        FoundDetails details = FoundDetails.of(
                report("Black umbrella", "Wooden handle", "accessories", "Library", "2026-12-05", "open"),
                Locale.UK);

        assertEquals("Black umbrella", details.title);
        assertEquals("Accessories", details.category);
        assertEquals("Library", details.location);
        assertEquals("5 Dec 2026", details.date);
        assertEquals("Wooden handle", details.description);
        assertFalse(details.returned);
    }

    @Test
    public void of_turnsMissingFieldsIntoEmptyText() {
        FoundDetails details = FoundDetails.of(report(null, null, null, null, null, null), Locale.UK);

        assertEquals("", details.title);
        assertEquals("", details.category);
        assertEquals("", details.location);
        assertEquals("", details.date);
        assertEquals("", details.description);
        assertFalse(details.returned);
    }

    @Test
    public void of_treatsBlankFieldsAsMissing() {
        FoundDetails details = FoundDetails.of(report("  ", " ", " ", "   ", " ", "open"), Locale.UK);

        assertEquals("", details.title);
        assertEquals("", details.category);
        assertEquals("", details.location);
        assertEquals("", details.date);
        assertEquals("", details.description);
    }

    @Test
    public void of_trimsText() {
        FoundDetails details = FoundDetails.of(
                report(" Keys ", " Two keys\non a ring ", "keys", " Gym ", " 2026-12-05 ", "open"), Locale.UK);

        assertEquals("Keys", details.title);
        assertEquals("Two keys\non a ring", details.description);
        assertEquals("Gym", details.location);
        assertEquals("5 Dec 2026", details.date);
    }

    @Test
    public void of_keepsAnUnreadableDateAsWritten() {
        FoundDetails details = FoundDetails.of(report("Keys", "", "keys", "Gym", "last week", "open"), Locale.UK);

        assertEquals("last week", details.date);
    }

    @Test
    public void of_marksReturnedOnlyForReturnedStatus() {
        assertTrue(FoundDetails.of(report("Keys", "", "keys", "", "", "returned"), Locale.UK).returned);
        assertFalse(FoundDetails.of(report("Keys", "", "keys", "", "", "open"), Locale.UK).returned);
        assertFalse(FoundDetails.of(report("Keys", "", "keys", "", "", "Returned"), Locale.UK).returned);
    }

    // ---- Contact state ----

    @Test
    public void contact_someoneElsesReportWithEmail_isContact() {
        assertEquals(FoundDetails.Contact.CONTACT, FoundDetails.contact("owner", "ayse@uni.edu.tr", "me"));
    }

    @Test
    public void contact_someoneElsesReportWithoutEmail_isNone() {
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact("owner", null, "me"));
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact("owner", "", "me"));
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact("owner", "   ", "me"));
    }

    @Test
    public void contact_myReport_isOwnSharedOrNotShared() {
        assertEquals(FoundDetails.Contact.OWN_SHARED, FoundDetails.contact("me", "me@uni.edu.tr", "me"));
        assertEquals(FoundDetails.Contact.OWN_NOT_SHARED, FoundDetails.contact("me", null, "me"));
        assertEquals(FoundDetails.Contact.OWN_NOT_SHARED, FoundDetails.contact("me", " ", "me"));
    }

    @Test
    public void contact_unknownUserOrOwner_isNeverOwn() {
        assertEquals(FoundDetails.Contact.CONTACT, FoundDetails.contact(null, "a@uni.edu.tr", null));
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact(null, null, "me"));
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact("", null, ""));
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact(" ", null, " "));
    }

    @Test
    public void contact_comparesUidsExactly() {
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact("Me", null, "me"));
        assertEquals(FoundDetails.Contact.NONE, FoundDetails.contact("me ", null, "me"));
    }

    // ---- Mail subject ----

    @Test
    public void mailSubject_addsTitle() {
        assertEquals("Lostly: Black umbrella", FoundDetails.mailSubject("Black umbrella"));
    }

    @Test
    public void mailSubject_missingTitle_usesFallback() {
        assertEquals("Lostly: found item", FoundDetails.mailSubject(null));
        assertEquals("Lostly: found item", FoundDetails.mailSubject(""));
        assertEquals("Lostly: found item", FoundDetails.mailSubject("  \n "));
    }

    @Test
    public void mailSubject_trimsAndKeepsOneLine() {
        assertEquals("Lostly: Two keys on a ring", FoundDetails.mailSubject("  Two keys\non   a ring "));
    }

    @Test
    public void mailSubject_keepsTurkishLetters() {
        assertEquals("Lostly: Şemsiye Kütüphane'de", FoundDetails.mailSubject("Şemsiye Kütüphane'de"));
    }
}
