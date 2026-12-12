package dev.hoyin1600p.dynamichammer.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.slf4j.Logger;

/** Shared Gson serializer and atomic file writer for client-side JSON files. */
final class ClientJsonFiles {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ClientJsonFiles() {
    }

    static void writeAtomically(Path file, String json, Logger logger) {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        boolean moved = false;
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(temporary, json, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
        } catch (IOException exception) {
            logger.warn("Could not save {}: {}", file.getFileName(), exception.getMessage());
        } finally {
            if (!moved) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupException) {
                    logger.debug("Could not delete temporary file {}: {}",
                            temporary.getFileName(), cleanupException.getMessage());
                }
            }
        }
    }
}
