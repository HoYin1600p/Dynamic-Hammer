package dev.hoyin1600p.dynamichammer.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Client-only named hammer configurations. Presets never leave this client. */
public final class HammerPresets {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Preset>>() { }.getType();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("dynamic_hammer_presets.json");

    private HammerPresets() { }

    public static List<Preset> load() {
        if (!Files.isRegularFile(FILE)) {
            return new ArrayList<>();
        }
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            List<Preset> presets = GSON.fromJson(reader, LIST_TYPE);
            return presets == null ? new ArrayList<>() : new ArrayList<>(presets);
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    public static void save(List<Preset> presets) {
        try {
            Path parent = FILE.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(presets, LIST_TYPE, writer);
            }
        } catch (Exception ignored) {
            // A failed client-side write should never affect hammer use or the server.
        }
    }

    public static final class Preset {
        public String name;
        public int widthRadius;
        public int heightRadius;
        public int offsetRight;
        public int offsetUp;
        public long[] customMask;

        public Preset() { }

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
