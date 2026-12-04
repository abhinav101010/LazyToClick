package com.lazytoclick.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("LazyToClick/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("lazytoclick.json");

    private static LazyToClickConfig config = new LazyToClickConfig();

    private ConfigManager() {
    }

    public static LazyToClickConfig get() {
        return config;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            config = new LazyToClickConfig();
            save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            LazyToClickConfig loaded = GSON.fromJson(reader, LazyToClickConfig.class);
            if (loaded == null) {
                LOGGER.warn("Config was empty; using defaults.");
                config = new LazyToClickConfig();
            } else {
                config = loaded;
                config.validate();
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Failed to load config; using defaults.", e);
            config = new LazyToClickConfig();
            backupCorruptConfig();
        }
        save();
    }

    public static void save() {
        config.validate();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save config.", e);
        }
    }

    private static void backupCorruptConfig() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                Files.copy(CONFIG_PATH, CONFIG_PATH.resolveSibling("lazytoclick.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to back up corrupt config.", e);
        }
    }

    public static Path getConfigPath() {
        return CONFIG_PATH;
    }
}
