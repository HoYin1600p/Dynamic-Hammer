package dev.hoyin1600p.dynamichammer.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeFilter;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Client-only preferences for Dynamic Hammer's optional update notices, stored in
 * {@code config/dynamichammer-client.json}. Settings from the old
 * {@code dynamichammer-client.toml} are carried over the first time the JSON file is created.
 */
public final class DynamicHammerClientConfig {
    static final String FILE_NAME = "dynamichammer-client.json";
    static final String LEGACY_FILE_NAME = "dynamichammer-client.toml";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Values values = new Values();
    private static Path file;

    private DynamicHammerClientConfig() {
    }

    /** Reads the config from {@code configDir}, creating it (or migrating the TOML file) when missing. */
    public static synchronized void load(Path configDir) {
        file = configDir.resolve(FILE_NAME);
        if (Files.isRegularFile(file)) {
            values = read(file);
            return;
        }
        values = readLegacy(configDir.resolve(LEGACY_FILE_NAME));
        save();
    }

    public static synchronized boolean updateChecksEnabled() {
        return values.checkForUpdates;
    }

    public static synchronized UpdateNoticeFilter updateNoticeFilter() {
        return values.updateTypes;
    }

    public static synchronized void setUpdateChecksEnabled(boolean enabled) {
        values.checkForUpdates = enabled;
        save();
    }

    public static synchronized void setUpdateNoticeFilter(UpdateNoticeFilter filter) {
        values.updateTypes = filter;
        save();
    }

    private static Values read(Path path) {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Values loaded = GSON.fromJson(reader, Values.class);
            return loaded == null ? new Values() : loaded.normalized();
        } catch (IOException | JsonParseException exception) {
            // Keep the file untouched so a hand edit can be fixed; run on defaults until then.
            LOGGER.warn("Could not read {}; using default settings: {}", path.getFileName(), exception.getMessage());
            return new Values();
        }
    }

    private static Values readLegacy(Path path) {
        Values migrated = new Values();
        if (!Files.isRegularFile(path)) {
            return migrated;
        }
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String line : lines) {
                int equals = line.indexOf('=');
                if (equals < 0 || line.trim().startsWith("#")) {
                    continue;
                }
                String key = line.substring(0, equals).trim();
                String value = line.substring(equals + 1).trim().replace("\"", "");
                if (key.equals("checkForUpdates")) {
                    migrated.checkForUpdates = !value.equalsIgnoreCase("false");
                } else if (key.equals("updateTypes")) {
                    migrated.updateTypes = UpdateNoticeFilter.fromConfigValue(value, UpdateNoticeFilter.CRITICAL);
                }
            }
        } catch (IOException exception) {
            LOGGER.warn("Could not read {}; using default settings: {}", path.getFileName(), exception.getMessage());
        }
        return migrated;
    }

    private static void save() {
        if (file == null) {
            return;
        }
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(temporary, GSON.toJson(values), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            LOGGER.warn("Could not save {}: {}", file.getFileName(), exception.getMessage());
        }
    }

    /** The JSON file's shape. Field names are the JSON keys. */
    static final class Values {
        boolean checkForUpdates = true;
        UpdateNoticeFilter updateTypes = UpdateNoticeFilter.CRITICAL;

        private Values normalized() {
            if (updateTypes == null) {
                updateTypes = UpdateNoticeFilter.CRITICAL;
            }
            return this;
        }
    }
}
