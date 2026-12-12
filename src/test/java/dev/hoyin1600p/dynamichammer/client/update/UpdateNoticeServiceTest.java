package dev.hoyin1600p.dynamichammer.client.update;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UpdateNoticeServiceTest {
    private static final String DOWNLOAD_URL =
            "https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers";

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
}
