package dev.hoyin1600p.dynamichammer.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNotice;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeService;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.function.BiFunction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DynamicHammerSettingsScreenTest {
    private static final String DOWNLOAD_URL =
            "https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers";
    private static BiFunction<String, Object[], String> english;

    @BeforeAll
    static void loadLang() throws Exception {
        JsonObject json;
        try (InputStream stream = DynamicHammerSettingsScreenTest.class.getResourceAsStream(
                "/assets/dynamichammer/lang/en_us.json")) {
            json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        english = (key, args) -> {
            String template = json.has(key) ? json.get(key).getAsString() : key;
            try {
                return String.format(Locale.ROOT, template, args == null ? new Object[0] : args);
            } catch (IllegalFormatException ignored) {
                return "Format error: " + template;
            }
        };
    }

    @Test
    void acceptsHttpsCurseForgeDownloadUrls() {
        assertTrue(UpdateNoticeService.isSafeDownloadUrl(DOWNLOAD_URL));
        assertTrue(UpdateNoticeService.isSafeDownloadUrl(
                "https://curseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertTrue(UpdateNoticeService.isSafeDownloadUrl(
                "https://media.curseforge.com/attachments/123/file.jar"));
        assertTrue(UpdateNoticeService.isSafeDownloadUrl(
                "HTTPS://WWW.CURSEFORGE.COM/minecraft/mc-mods/dynamic-hammers"));
    }

    @Test
    void rejectsNonHttpsAndNonCurseForgeUrls() {
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(
                "http://www.curseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(
                "https://evilcurseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(
                "https://curseforge.com.evil.com/minecraft/mc-mods/dynamic-hammers"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(
                "https://example.com/download"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(
                "https://curseforge.com@evil.com/download"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl("javascript:alert(1)"));
    }

    @Test
    void rejectsNullBlankAndMalformedUrls() {
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(null));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(""));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl("   "));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl("not a valid url"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl("https://.curseforge.com/mod"));
        assertFalse(UpdateNoticeService.isSafeDownloadUrl(
                "  https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers  "));
    }

    @Test
    void formatsCriticalAndNormalUpdateBadgeLabels() {
        UpdateNotice criticalWithMessage = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "1.4.0",
                UpdateNotice.Severity.CRITICAL,
                "Fixes crash on Vault 3.22.4",
                DOWNLOAD_URL
        );
        UpdateNotice criticalWithoutMessage = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "1.4.0",
                UpdateNotice.Severity.CRITICAL,
                "",
                DOWNLOAD_URL
        );
        UpdateNotice normalWithMessage = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "1.4.0",
                UpdateNotice.Severity.NORMAL,
                "Adds quick presets",
                DOWNLOAD_URL
        );
        UpdateNotice normalWithoutMessage = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "1.4.0",
                UpdateNotice.Severity.NORMAL,
                "",
                DOWNLOAD_URL
        );
        UpdateNotice whitespaceMessage = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "1.4.0",
                UpdateNotice.Severity.CRITICAL,
                "   \t  ",
                DOWNLOAD_URL
        );

        assertEquals(
                "Critical Update (v1.4.0) - Fixes crash on Vault 3.22.4",
                DynamicHammerSettingsScreen.formatUpdateBadgeLabel(criticalWithMessage, english)
        );
        assertEquals(
                "Critical Update (v1.4.0)",
                DynamicHammerSettingsScreen.formatUpdateBadgeLabel(criticalWithoutMessage, english)
        );
        assertEquals(
                "Update Available (v1.4.0) - Adds quick presets",
                DynamicHammerSettingsScreen.formatUpdateBadgeLabel(normalWithMessage, english)
        );
        assertEquals(
                "Update Available (v1.4.0)",
                DynamicHammerSettingsScreen.formatUpdateBadgeLabel(normalWithoutMessage, english)
        );
        assertEquals(
                "Critical Update (v1.4.0)",
                DynamicHammerSettingsScreen.formatUpdateBadgeLabel(whitespaceMessage, english)
        );
    }
}
