package com.lostly.campus.feature.lost;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LostContactTest {
    @Test
    public void returnedReportsShowNoContact() {
        assertEquals(LostContact.State.RETURNED, LostContact.of("a", "returned", "a@example.com", "+905321234567", "b"));
        assertEquals(LostContact.State.RETURNED, LostContact.of("a", "returned", null, null, "a"));
    }

    @Test
    public void othersSeeTheSharedContactOrNone() {
        assertEquals(LostContact.State.CONTACT, LostContact.of("a", "open", "a@example.com", null, "b"));
        assertEquals(LostContact.State.CONTACT, LostContact.of("a", "open", null, "+905321234567", "b"));
        assertEquals(LostContact.State.NONE, LostContact.of("a", "open", null, " ", "b"));
        assertEquals(LostContact.State.CONTACT, LostContact.of("a", "open", "a@example.com", null, null));
    }

    @Test
    public void theOwnerSeesWhatTheyShared() {
        assertEquals(LostContact.State.OWN_SHARED, LostContact.of("a", "open", "a@example.com", null, "a"));
        assertEquals(LostContact.State.OWN_NONE, LostContact.of("a", "open", "", null, "a"));
        assertEquals(LostContact.State.NONE, LostContact.of(null, "open", null, null, ""));
    }

    @Test
    public void whatsappLinkKeepsDigitsOnly() {
        assertEquals("https://wa.me/905321234567", LostContact.whatsappLink("+905321234567"));
        assertEquals("https://wa.me/905321234567", LostContact.whatsappLink(" +90 532 123 45 67 "));
    }
}
