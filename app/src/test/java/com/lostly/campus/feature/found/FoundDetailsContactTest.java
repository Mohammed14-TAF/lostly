package com.lostly.campus.feature.found;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Locale;
import org.junit.Test;

/** The contact part of the details sheet: email, WhatsApp and the mail subject (FoundDetails). */
public class FoundDetailsContactTest {
    private static FoundList.Report handover(String handover, String place, String note, String status) {
        return new FoundList.Report("r1", "found", "Keys", null, "keys", "library", "2026-12-05", status,
                "alice", "alice@example.com", null, handover, place, note);
    }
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

    @Test
    public void showsContact_onlyForKeptItemsThatAreNotReturned() {
        assertTrue(FoundDetails.showsContact(false, false));
        assertFalse(FoundDetails.showsContact(false, true));
        assertFalse(FoundDetails.showsContact(true, false));
        assertFalse(FoundDetails.showsContact(true, true));
    }

    @Test
    public void showsContact_hiddenForReturnedReportFromItsFields() {
        FoundDetails returned = FoundDetails.of(handover("keep", null, null, "returned"), Locale.UK);
        FoundDetails dropoff = FoundDetails.of(handover(" dropoff ", "library", null, "open"), Locale.UK);

        assertFalse(FoundDetails.showsContact(returned.returned, returned.dropoff));
        assertFalse(FoundDetails.showsContact(dropoff.returned, dropoff.dropoff));
    }

    @Test
    public void whatsapp_someoneElsesKeptReportShowsTheButton() {
        assertEquals(FoundDetails.Whatsapp.CONTACT, FoundDetails.whatsapp("alice", "+905321234567", "bob", true));
        assertEquals(FoundDetails.Whatsapp.CONTACT, FoundDetails.whatsapp("alice", "+905321234567", null, true));
    }

    @Test
    public void whatsapp_myReportOffersStopSharing() {
        assertEquals(FoundDetails.Whatsapp.OWN_SHARED, FoundDetails.whatsapp("alice", " +905321234567 ", "alice", true));
    }

    @Test
    public void whatsapp_noNumberShowsNothing() {
        for (String none : new String[] {null, "", "   "}) {
            assertEquals(FoundDetails.Whatsapp.NONE, FoundDetails.whatsapp("alice", none, "bob", true));
            assertEquals(FoundDetails.Whatsapp.NONE, FoundDetails.whatsapp("alice", none, "alice", true));
        }
    }

    @Test
    public void whatsapp_nothingForReturnedOrDropoffReports() {
        FoundDetails returned = FoundDetails.of(handover(null, null, null, "returned"), Locale.UK);
        FoundDetails dropoff = FoundDetails.of(handover("dropoff", "library", null, "open"), Locale.UK);
        boolean returnedShown = FoundDetails.showsContact(returned.returned, returned.dropoff);
        boolean dropoffShown = FoundDetails.showsContact(dropoff.returned, dropoff.dropoff);

        assertEquals(FoundDetails.Whatsapp.NONE, FoundDetails.whatsapp("alice", "+905321234567", "bob", returnedShown));
        assertEquals(FoundDetails.Whatsapp.NONE, FoundDetails.whatsapp("alice", "+905321234567", "alice", dropoffShown));
    }

    @Test
    public void saysNoContact_onlyWithoutEmailAndWhatsapp() {
        assertTrue(FoundDetails.saysNoContact(FoundDetails.Contact.NONE, FoundDetails.Whatsapp.NONE));
        assertFalse(FoundDetails.saysNoContact(FoundDetails.Contact.NONE, FoundDetails.Whatsapp.CONTACT));
        assertFalse(FoundDetails.saysNoContact(FoundDetails.Contact.CONTACT, FoundDetails.Whatsapp.NONE));
        assertFalse(FoundDetails.saysNoContact(FoundDetails.Contact.OWN_NOT_SHARED, FoundDetails.Whatsapp.NONE));
    }

    @Test
    public void whatsappLink_usesDigitsWithoutPlus() {
        assertEquals("https://wa.me/905321234567", FoundDetails.whatsappLink("+905321234567"));
        assertEquals("https://wa.me/963944123456", FoundDetails.whatsappLink(" +963944123456 "));
    }

    @Test
    public void markReturned_onlyMyOwnOpenReport() {
        assertTrue(FoundDetails.canMarkReturned("alice", "open", "alice"));
        assertTrue(FoundDetails.canMarkReturned("alice", null, "alice"));
        assertFalse(FoundDetails.canMarkReturned("alice", "returned", "alice"));
        assertFalse(FoundDetails.canMarkReturned("alice", "open", "bob"));
        assertFalse(FoundDetails.canMarkReturned(null, "open", null));
    }

    @Test
    public void delete_onlyMyOwnReportWithoutQuestion() {
        assertTrue(FoundDetails.canDelete("alice", null, "alice"));
        assertTrue(FoundDetails.canDelete("alice", " ", "alice"));
        assertFalse(FoundDetails.canDelete("alice", "What colour is it?", "alice"));
        assertFalse(FoundDetails.canDelete("alice", null, "bob"));
        assertFalse(FoundDetails.canDelete("", null, ""));
    }
}
