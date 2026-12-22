package com.lostly.campus.feature.share;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Uses the app's real strings_share.xml files. Whole texts are compared, so any extra line (a leak) fails. */
public class ReportShareTextTest {
    private static final Locale TURKISH = new Locale("tr");
    private static final Locale ARABIC = new Locale("ar");
    private static final String LINK = "https://github.com/Mohammed14-TAF/lostly/releases";

    @Test public void english() throws Exception {
        assertEquals("Lost item\nBlack backpack\nPlace: Library\nDate: 5 Dec 2026\nDownload Lostly: " + LINK,
                share("values", "share_type_lost", "Black backpack", "library", "2026-12-05", Locale.ENGLISH));
        assertEquals("Found item\nKeys\nPlace: Library\nDate: 5 Dec 2026\nDownload Lostly: " + LINK,
                share("values", "share_type_found", "Keys", "library", "2026-12-05", Locale.ENGLISH));
    }

    @Test public void turkish() throws Exception {
        assertEquals("Kayıp eşya\nSiyah çanta\nYer: Kütüphane\nTarih: 5 Ara 2026\nLostly'yi indir: " + LINK,
                share("values-tr", "share_type_lost", "Siyah çanta", "library", "2026-12-05", TURKISH));
        assertEquals("Bulunan eşya\nAnahtar\nYer: Kütüphane\nTarih: 5 Ara 2026\nLostly'yi indir: " + LINK,
                share("values-tr", "share_type_found", "Anahtar", "library", "2026-12-05", TURKISH));
    }

    @Test public void arabic() throws Exception {
        assertEquals("غرض مفقود\nحقيبة سوداء\nالمكان: المكتبة\nالتاريخ: 5 ديسمبر 2026\nتنزيل Lostly: " + LINK,
                share("values-ar", "share_type_lost", "حقيبة سوداء", "library", "2026-12-05", ARABIC));
        assertEquals("غرض موجود\nمفاتيح\nالمكان: المكتبة\nالتاريخ: 5 ديسمبر 2026\nتنزيل Lostly: " + LINK,
                share("values-ar", "share_type_found", "مفاتيح", "library", "2026-12-05", ARABIC));
    }

    @Test public void typedPlaceIsKeptInEveryLanguage() throws Exception {
        assertTrue(lost("values", " Block C ", Locale.ENGLISH).contains("\nPlace: Block C\n"));
        assertTrue(lost("values-tr", "Block C", TURKISH).contains("\nYer: Block C\n"));
        assertTrue(lost("values-ar", "Block C", ARABIC).contains("\nالمكان: Block C\n"));
    }

    @Test public void missingFieldsLeaveTheirLinesOut() throws Exception {
        String expected = "Lost item\nDownload Lostly: " + LINK;
        assertEquals(expected, share("values", "share_type_lost", null, null, null, Locale.ENGLISH));
        assertEquals(expected, share("values", "share_type_lost", " ", " ", "", Locale.ENGLISH));
    }

    @Test public void titleIsOneLineAndPercentSignsAreSafe() throws Exception {
        assertTrue(share("values", "share_type_lost", " 100%\n  %s bag ", "library", "2026-12-05", Locale.ENGLISH)
                .startsWith("Lost item\n100% %s bag\nPlace: "));
    }

    @Test public void noContactDetailsInAnyLanguage() throws Exception {
        assertNoContact(lost("values", "library", Locale.ENGLISH));
        assertNoContact(lost("values-tr", "library", TURKISH));
        assertNoContact(lost("values-ar", "library", ARABIC));
    }

    @Test public void onlyReturnedReportsCannotBeShared() {
        assertFalse(ReportShareText.canShare("returned"));
        assertTrue(ReportShareText.canShare("open"));
        assertTrue(ReportShareText.canShare(null));
    }

    private static void assertNoContact(String text) {
        assertFalse(text, text.contains("@"));
        assertFalse(text, text.contains("wa.me"));
        assertFalse(text, text.matches("(?s).*\\d{7,}.*"));
    }

    private static String lost(String folder, String location, Locale locale) throws Exception {
        return share(folder, "share_type_lost", "Bag", location, "2026-12-05", locale);
    }

    private static String share(String folder, String type, String title, String location, String date, Locale locale)
            throws Exception {
        Map<String, String> strings = strings(folder);
        return ReportShareText.build(strings.get(type), strings.get("share_place"), strings.get("share_date"),
                strings.get("share_download"), title, location, date, locale);
    }

    /** Gradle runs unit tests in the app folder. */
    private static Map<String, String> strings(String folder) throws Exception {
        NodeList nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/" + folder + "/strings_share.xml")).getElementsByTagName("string");
        Map<String, String> strings = new HashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element string = (Element) nodes.item(i);
            strings.put(string.getAttribute("name"), string.getTextContent().replace("\\'", "'"));
        }
        return strings;
    }
}
