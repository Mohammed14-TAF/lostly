package com.lostly.campus.feature.found;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.feature.home.ReportLabels;
import java.time.LocalDate;
import java.util.Arrays;
import org.junit.Test;

public class FoundFormTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private static ItemDraft valid() {
        return FoundForm.draft(" Black umbrella ", "Folded, with a wooden handle.", "accessories", "Library, 2nd floor", "2026-12-07");
    }

    private static FoundForm.Field fieldOf(ItemDraft draft) {
        try {
            FoundForm.validate(draft, TODAY);
        } catch (IllegalArgumentException error) {
            return FoundForm.fieldFor(error);
        }
        fail("Expected the draft to be rejected");
        return null;
    }

    @Test public void categoriesAreTheAgreedKeys() {
        assertEquals(Arrays.asList("electronics", "keys", "cards", "wallet", "bags", "books", "clothing", "accessories", "other"),
                FoundForm.CATEGORIES);
        assertEquals("Electronics", ReportLabels.category(FoundForm.CATEGORIES.get(0)));
    }

    @Test public void draftIsAFoundReport() {
        ItemDraft draft = valid();
        assertEquals("found", draft.type);
        assertEquals("Black umbrella", draft.title);
        FoundForm.validate(draft, TODAY);
    }

    @Test public void todayAndPastAreAllowedButFutureIsNot() {
        assertFalse(FoundForm.isFuture("2026-12-08", TODAY));
        assertFalse(FoundForm.isFuture("2020-01-01", TODAY));
        assertTrue(FoundForm.isFuture("2026-12-09", TODAY));
        assertFalse(FoundForm.isFuture("not-a-date", TODAY));
        assertFalse(FoundForm.isFuture("", TODAY));
    }

    @Test public void errorsPointAtTheRightField() {
        assertEquals(FoundForm.Field.TITLE, fieldOf(FoundForm.draft(" ", "d", "keys", "l", "2026-12-01")));
        assertEquals(FoundForm.Field.DESCRIPTION, fieldOf(FoundForm.draft("t", "", "keys", "l", "2026-12-01")));
        assertEquals(FoundForm.Field.CATEGORY, fieldOf(FoundForm.draft("t", "d", "", "l", "2026-12-01")));
        assertEquals(FoundForm.Field.CATEGORY, fieldOf(FoundForm.draft("t", "d", "phones", "l", "2026-12-01")));
        assertEquals(FoundForm.Field.LOCATION, fieldOf(FoundForm.draft("t", "d", "keys", "", "2026-12-01")));
        assertEquals(FoundForm.Field.DATE, fieldOf(FoundForm.draft("t", "d", "keys", "l", "")));
        assertEquals(FoundForm.Field.DATE, fieldOf(FoundForm.draft("t", "d", "keys", "l", "2026-02-30")));
        assertEquals(FoundForm.Field.DATE, fieldOf(FoundForm.draft("t", "d", "keys", "l", "2026-12-09")));
        assertEquals(FoundForm.Field.OTHER, FoundForm.fieldFor(new IllegalArgumentException("Something else")));
    }

    @Test public void pickerMillisBecomeIsoDatesWithoutTimeZoneShift() {
        long dec7Utc = 1796601600000L; // 2026-12-07T00:00:00Z
        assertEquals("2026-12-07", FoundForm.isoDateFromPickerMillis(dec7Utc));
        assertEquals("2026-12-07", FoundForm.isoDateFromPickerMillis(dec7Utc + 23L * 60 * 60 * 1000));
        assertEquals(dec7Utc, FoundForm.pickerMillisFromIsoDate("2026-12-07"));
        assertEquals("1969-12-31", FoundForm.isoDateFromPickerMillis(-1));
    }

    @Test public void latestPickerDayIsToday() {
        assertEquals("2026-12-08", FoundForm.isoDateFromPickerMillis(FoundForm.latestPickerMillis(TODAY)));
    }

    @Test
    public void secretQuestionAndAnswerAreBothOrNeither() {
        assertEquals(FoundForm.Secret.OK, FoundForm.checkSecret("", null));
        assertEquals(FoundForm.Secret.OK, FoundForm.checkSecret("Which sticker?", "A star"));
        assertEquals(FoundForm.Secret.ANSWER_MISSING, FoundForm.checkSecret("Which sticker?", "  "));
        assertEquals(FoundForm.Secret.QUESTION_MISSING, FoundForm.checkSecret(" ", "A star"));
        String q150 = new String(new char[150]).replace('\0', 'a');
        String a101 = new String(new char[101]).replace('\0', 'a');
        assertEquals(FoundForm.Secret.OK, FoundForm.checkSecret(q150, "A star"));
        assertEquals(FoundForm.Secret.TOO_LONG, FoundForm.checkSecret(q150 + "a", "A star"));
        assertEquals(FoundForm.Secret.TOO_LONG, FoundForm.checkSecret("Which sticker?", a101));
    }

    @Test
    public void checkDropoff_needsAPlace() {
        assertEquals(FoundForm.Dropoff.PLACE_MISSING, FoundForm.checkDropoff(null, null));
        assertEquals(FoundForm.Dropoff.PLACE_MISSING, FoundForm.checkDropoff("", "At the desk"));
        assertEquals(FoundForm.Dropoff.PLACE_MISSING, FoundForm.checkDropoff("   ", null));
    }

    @Test
    public void checkDropoff_noteIsOptional() {
        assertEquals(FoundForm.Dropoff.OK, FoundForm.checkDropoff("library", null));
        assertEquals(FoundForm.Dropoff.OK, FoundForm.checkDropoff("library", "   "));
        assertEquals(FoundForm.Dropoff.OK, FoundForm.checkDropoff(" Kütüphane girişi ", " Güvenliğe sorun "));
    }

    @Test
    public void checkDropoff_limitsCountTrimmedText() {
        String place = "ı".repeat(120);
        String note = "ğ".repeat(150);
        assertEquals(FoundForm.Dropoff.OK, FoundForm.checkDropoff("  " + place + "  ", " " + note + " "));
        assertEquals(FoundForm.Dropoff.PLACE_TOO_LONG, FoundForm.checkDropoff(place + "ı", null));
        assertEquals(FoundForm.Dropoff.NOTE_TOO_LONG, FoundForm.checkDropoff("library", note + "ğ"));
    }

    @Test
    public void whatsapp_blankMeansNotShared() {
        assertNull(FoundForm.whatsapp(null));
        assertNull(FoundForm.whatsapp(""));
        assertNull(FoundForm.whatsapp("   "));
        assertFalse(FoundForm.isWhatsappInvalid(null));
        assertFalse(FoundForm.isWhatsappInvalid("   "));
    }

    @Test
    public void whatsapp_typedNumbersAreNormalized() {
        assertEquals("+905321234567", FoundForm.whatsapp("(0532) 123-45-67"));
        assertEquals("+963944123456", FoundForm.whatsapp("+963 944 123 456"));
        assertFalse(FoundForm.isWhatsappInvalid("0532 123 45 67"));
    }

    @Test
    public void whatsapp_invalidNumbersAreFlagged() {
        assertTrue(FoundForm.isWhatsappInvalid("0532"));
        assertTrue(FoundForm.isWhatsappInvalid("numaram yok"));
        assertTrue(FoundForm.isWhatsappInvalid("+1234567890123456"));
    }
}
