package dev.hoyin1600p.dynamichammer.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNotice;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeFilter;
import dev.hoyin1600p.dynamichammer.hammer.HammerSettings;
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

    @Test
    void formatsHammerPresetAndFilterSummaries() {
        HammerSettings.Configuration nonHammer = new HammerSettings.Configuration(
                false, 0, 0, 0, 0, 0, 0, null
        );
        HammerSettings.Configuration rectangular = new HammerSettings.Configuration(
                true, 4, 2, 1, 0, 0, 10, null
        );
        HammerSettings.Configuration custom = new HammerSettings.Configuration(
                true, 4, 3, 2, 0, 0, 10, HammerSettings.fullMask(3, 2)
        );

        assertEquals(
                "Hold a Vault Hunters hammer in-game to configure its mining area.",
                DynamicHammerSettingsScreen.formatHammerSummary(nonHammer, english)
        );
        assertEquals(
                "Current area: 5 \u00D7 3",
                DynamicHammerSettingsScreen.formatHammerSummary(rectangular, english)
        );
        assertEquals(
                "Custom shape (7 \u00D7 5)",
                DynamicHammerSettingsScreen.formatHammerSummary(custom, english)
        );

        assertEquals("No saved presets yet.", DynamicHammerSettingsScreen.formatPresetSummary(0, english));
        assertEquals("1 saved preset", DynamicHammerSettingsScreen.formatPresetSummary(1, english));
        assertEquals("4 saved presets", DynamicHammerSettingsScreen.formatPresetSummary(4, english));

        assertEquals("Critical Only", DynamicHammerSettingsScreen.formatFilterLabel(UpdateNoticeFilter.CRITICAL, english));
        assertEquals("All Updates", DynamicHammerSettingsScreen.formatFilterLabel(UpdateNoticeFilter.ALL, english));
    }
}
