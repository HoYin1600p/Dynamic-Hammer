package dev.hoyin1600p.dynamichammer.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DynamicHammerClientConfigTest {
    @TempDir
    Path configDir;

    @AfterEach
    void tearDown() {
        DynamicHammerClientConfig.resetForTesting();
    }

    @Test
    void createsDefaultsWhenNoConfigExists() {
        DynamicHammerClientConfig.load(configDir);

        assertTrue(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals(UpdateNoticeFilter.CRITICAL, DynamicHammerClientConfig.updateNoticeFilter());
        assertTrue(Files.isRegularFile(configDir.resolve(DynamicHammerClientConfig.FILE_NAME)));
    }

    @Test
    void carriesOverTheOldTomlSettings() throws IOException {
        Files.writeString(configDir.resolve(DynamicHammerClientConfig.LEGACY_FILE_NAME), """
                [updates]
                \t#Enable asynchronous client update checks and notices.
                \tcheckForUpdates = false
                \t#CRITICAL shows only critical notices (the default).
                \t#Allowed Values: CRITICAL, ALL
                \tupdateTypes = "ALL"
                """, StandardCharsets.UTF_8);

        DynamicHammerClientConfig.load(configDir);

        assertFalse(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals(UpdateNoticeFilter.ALL, DynamicHammerClientConfig.updateNoticeFilter());
        DynamicHammerClientConfig.load(configDir);
        assertFalse(DynamicHammerClientConfig.updateChecksEnabled());
    }

    @Test
    void keepsACorruptFileAndUsesDefaults() throws IOException {
        Path file = configDir.resolve(DynamicHammerClientConfig.FILE_NAME);
        Files.writeString(file, "{ not json", StandardCharsets.UTF_8);

        DynamicHammerClientConfig.load(configDir);

        assertTrue(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals("{ not json", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void unknownUpdateTypeFallsBackToCritical() throws IOException {
        Files.writeString(configDir.resolve(DynamicHammerClientConfig.FILE_NAME),
                "{\"checkForUpdates\": false, \"updateTypes\": \"SOMETIMES\"}", StandardCharsets.UTF_8);

        DynamicHammerClientConfig.load(configDir);

        assertFalse(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals(UpdateNoticeFilter.CRITICAL, DynamicHammerClientConfig.updateNoticeFilter());
    }

    @Test
    void savesChangesForTheNextLaunch() {
        DynamicHammerClientConfig.load(configDir);
        DynamicHammerClientConfig.setUpdateChecksEnabled(false);
        DynamicHammerClientConfig.setUpdateNoticeFilter(UpdateNoticeFilter.ALL);

        DynamicHammerClientConfig.load(configDir);

        assertFalse(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals(UpdateNoticeFilter.ALL, DynamicHammerClientConfig.updateNoticeFilter());
    }

    @Test
    void applyHelpersAndResetPersistDefaultsCleanly() {
        DynamicHammerClientConfig.load(configDir);
        DynamicHammerClientConfig.applyUpdateChecksEnabled(false);
        DynamicHammerClientConfig.applyUpdateNoticeFilter(UpdateNoticeFilter.ALL);

        assertFalse(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals(UpdateNoticeFilter.ALL, DynamicHammerClientConfig.updateNoticeFilter());

        DynamicHammerClientConfig.resetUpdateDefaults();
        DynamicHammerClientConfig.load(configDir);

        assertTrue(DynamicHammerClientConfig.updateChecksEnabled());
        assertEquals(UpdateNoticeFilter.CRITICAL, DynamicHammerClientConfig.updateNoticeFilter());
    }
}
