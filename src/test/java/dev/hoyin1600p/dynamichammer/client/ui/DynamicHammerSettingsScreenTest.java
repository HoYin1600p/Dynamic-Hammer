package dev.hoyin1600p.dynamichammer.client.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DynamicHammerSettingsScreenTest {
    @Test
    void acceptsHttpsCurseForgeDownloadUrls() {
        assertTrue(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertTrue(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://curseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertTrue(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://media.curseforge.com/attachments/123/file.jar"));
        assertTrue(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "  HTTPS://WWW.CURSEFORGE.COM/minecraft/mc-mods/dynamic-hammers  "));
    }

    @Test
    void rejectsNonHttpsAndNonCurseForgeUrls() {
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "http://www.curseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://evilcurseforge.com/minecraft/mc-mods/dynamic-hammers"));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://curseforge.com.evil.com/minecraft/mc-mods/dynamic-hammers"));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://example.com/download"));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(
                "https://curseforge.com@evil.com/download"));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl("javascript:alert(1)"));
    }

    @Test
    void rejectsNullBlankAndMalformedUrls() {
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(null));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl(""));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl("   "));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl("not a valid url"));
        assertFalse(DynamicHammerSettingsScreen.isSafeHttpsUrl("https://.curseforge.com/mod"));
    }
}
