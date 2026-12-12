package dev.hoyin1600p.dynamichammer.client.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HammerPresetsTest {
    @TempDir
    Path configDir;

    @Test
    void roundTripsPresets() {
        Path file = configDir.resolve(HammerPresets.FILE_NAME);
        HammerPresets.save(file, List.of(
                new HammerPresets.Preset("Tunnel", 1, 2, 0, -1, null),
                new HammerPresets.Preset("Cross", 3, 3, 1, 0, new long[] {5L, 0L, 0L, 0L, 0L})));

        List<HammerPresets.Preset> loaded = HammerPresets.load(file);

        assertEquals(2, loaded.size());
        assertEquals("Tunnel", loaded.get(0).name);
        assertEquals(-1, loaded.get(0).offsetUp);
        assertNull(loaded.get(0).maskCopy());
        assertArrayEquals(new long[] {5L, 0L, 0L, 0L, 0L}, loaded.get(1).maskCopy());
        assertFalse(Files.exists(file.resolveSibling(HammerPresets.FILE_NAME + ".tmp")));
    }

    @Test
    void skipsEntriesWithoutAName() throws IOException {
        Path file = configDir.resolve(HammerPresets.FILE_NAME);
        Files.writeString(file, """
                [null, {"widthRadius": 2}, {"name": "  "}, {"name": "Kept", "widthRadius": 2, "heightRadius": 1}]
                """, StandardCharsets.UTF_8);

        List<HammerPresets.Preset> loaded = HammerPresets.load(file);

        assertEquals(1, loaded.size());
        assertEquals("Kept", loaded.get(0).name);
    }

    @Test
    void movesAnUnreadableFileAsideInsteadOfLosingIt() throws IOException {
        Path file = configDir.resolve(HammerPresets.FILE_NAME);
        Files.writeString(file, "[{ broken", StandardCharsets.UTF_8);

        assertTrue(HammerPresets.load(file).isEmpty());
        HammerPresets.save(file, List.of(new HammerPresets.Preset("New", 1, 1, 0, 0, null)));

        Path broken = file.resolveSibling(HammerPresets.FILE_NAME + ".broken");
        assertEquals("[{ broken", Files.readString(broken, StandardCharsets.UTF_8));
        assertEquals("New", HammerPresets.load(file).get(0).name);
    }

    @Test
    void missingFileMeansNoPresets() {
        assertTrue(HammerPresets.load(configDir.resolve(HammerPresets.FILE_NAME)).isEmpty());
    }

    @Test
    void cleansUpTemporaryFileWhenAtomicMoveFails() throws IOException {
        Path blockedTarget = configDir.resolve(HammerPresets.FILE_NAME);
        Files.createDirectories(blockedTarget);
        Files.writeString(blockedTarget.resolve("blocker.txt"), "occupied", StandardCharsets.UTF_8);

        HammerPresets.save(blockedTarget, List.of(new HammerPresets.Preset("Blocked", 1, 1, 0, 0, null)));

        assertFalse(Files.exists(blockedTarget.resolveSibling(HammerPresets.FILE_NAME + ".tmp")));
    }
}
