package net.vanillabackport.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Minimal JSON configuration read from {@code config/vanilla_backport.json}.
 * Uses Gson only; no Fabric API or third-party config library is required.
 */
public final class VanillaBackportConfig {
    private static final Logger LOGGER = LogManager.getLogger("vanilla_backport");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static volatile boolean copperBulbOneTickDelay = false;

    private VanillaBackportConfig() {
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("vanilla_backport.json");
        Data data = new Data();
        try {
            if (Files.exists(path)) {
                try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    Data parsed = GSON.fromJson(reader, Data.class);
                    if (parsed != null) {
                        data = parsed;
                    }
                }
            } else {
                Path parent = path.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(data, writer);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to read {}, using defaults", path, e);
        }
        copperBulbOneTickDelay = data.copperBulbOneTickDelay;
        LOGGER.info("Loaded config: copperBulbOneTickDelay={}", copperBulbOneTickDelay);
    }

    /**
     * When false (default), copper bulbs follow the 1.21 release behaviour (0 game tick delay).
     * When true, neighbour updates schedule a 1 game tick delayed toggle.
     */
    public static boolean isCopperBulbOneTickDelay() {
        return copperBulbOneTickDelay;
    }

    private static final class Data {
        boolean copperBulbOneTickDelay = false;
    }
}
