package dev.hoyin1600p.dynamichammer.client.config;

import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

/** Client-only named hammer configurations. Presets never leave this client. */
public final class HammerPresets {
    static final String FILE_NAME = "dynamic_hammer_presets.json";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Type LIST_TYPE = new TypeToken<List<Preset>>() { }.getType();

    private HammerPresets() {
    }

    public static List<Preset> load() {
        return load(file());
    }

    public static void save(List<Preset> presets) {
        save(file(), presets);
    }

    /**
     * Reads the presets, skipping entries without a name. An unreadable file is moved aside to
     * {@code <name>.broken} so the next save cannot overwrite the player's presets.
     */
    static List<Preset> load(Path file) {
        if (!Files.isRegularFile(file)) {
            return new ArrayList<>();
        }
        List<Preset> loaded;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            loaded = ClientJsonFiles.GSON.fromJson(reader, LIST_TYPE);
        } catch (IOException | JsonParseException exception) {
            moveAside(file, exception);
            return new ArrayList<>();
        }
        List<Preset> presets = new ArrayList<>();
        if (loaded != null) {
            for (Preset preset : loaded) {
                if (preset != null && preset.name != null && !preset.name.isBlank()) {
                    presets.add(preset);
                }
            }
        }
        return presets;
    }

    static void save(Path file, List<Preset> presets) {
        // A failed client-side write should never affect hammer use or the server.
        ClientJsonFiles.writeAtomically(file, ClientJsonFiles.GSON.toJson(presets, LIST_TYPE), LOGGER);
    }

    private static void moveAside(Path file, Exception cause) {
        Path broken = file.resolveSibling(file.getFileName() + ".broken");
        try {
            Files.move(file, broken, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Could not read {} ({}); moved it to {}", file.getFileName(), cause.getMessage(),
                    broken.getFileName());
        } catch (IOException exception) {
            LOGGER.warn("Could not read {}: {}", file.getFileName(), cause.getMessage());
        }
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }

    public static final class Preset {
        public String name;
        public int widthRadius;
        public int heightRadius;
        public int offsetRight;
        public int offsetUp;
        public long[] customMask;

        public Preset() {
        }

        public Preset(String name, int widthRadius, int heightRadius, int offsetRight,
                      int offsetUp, long[] customMask) {
            this.name = name;
            this.widthRadius = widthRadius;
            this.heightRadius = heightRadius;
            this.offsetRight = offsetRight;
            this.offsetUp = offsetUp;
            this.customMask = customMask == null ? null : customMask.clone();
        }

        public long[] maskCopy() {
            return customMask == null ? null : customMask.clone();
        }
    }
}
