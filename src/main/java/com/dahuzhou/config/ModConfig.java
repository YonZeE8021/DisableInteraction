package com.dahuzhou.config;

import com.dahuzhou.DisableInteraction;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Configuration manager for DisableInteraction mod.
 * Handles loading, saving and reloading of block interaction settings.
 */
public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE_NAME = "disableinteraction.json";
    private static final String CONFIG_DIR = "config";

    private static ModConfig instance;
    private final Path configPath;
    private final DisabledBlocks disabledBlocks;

    // Configuration options
    private boolean whitelistMode = false;

    private ModConfig(Path configPath) {
        this.configPath = configPath;
        this.disabledBlocks = new DisabledBlocks();
    }

    /**
     * Initialize the configuration system.
     */
    public static ModConfig init() {
        if (instance != null) {
            return instance;
        }

        Path configDir = Path.of(CONFIG_DIR);
        Path configPath = configDir.resolve(CONFIG_FILE_NAME);

        try {
            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }
        } catch (IOException e) {
            DisableInteraction.LOGGER.error("Failed to create config directory", e);
        }

        instance = new ModConfig(configPath);
        instance.load();

        return instance;
    }

    /**
     * Get the singleton instance.
     */
    public static ModConfig getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ModConfig not initialized");
        }
        return instance;
    }

    /**
     * Get the disabled blocks registry.
     */
    public DisabledBlocks getDisabledBlocks() {
        return disabledBlocks;
    }

    /**
     * Check if whitelist mode is enabled.
     * In whitelist mode, only blocks in the list can be interacted with.
     */
    public boolean isWhitelistMode() {
        return whitelistMode;
    }

    /**
     * Set whitelist mode.
     */
    public void setWhitelistMode(boolean whitelistMode) {
        this.whitelistMode = whitelistMode;
        save();
    }

    /**
     * Load configuration from file.
     */
    public void load() {
        if (!Files.exists(configPath)) {
            DisableInteraction.LOGGER.info("Config file not found, creating default config");
            save();
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(configPath)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            parseConfig(json);
            DisableInteraction.LOGGER.info("Loaded configuration with {} disabled blocks", disabledBlocks.size());
        } catch (JsonParseException e) {
            DisableInteraction.LOGGER.error("Failed to parse config file", e);
            // Keep defaults
        } catch (IOException e) {
            DisableInteraction.LOGGER.error("Failed to read config file", e);
        }
    }

    /**
     * Save configuration to file.
     */
    public void save() {
        JsonObject json = serializeConfig();
        
        try (BufferedWriter writer = Files.newBufferedWriter(configPath)) {
            GSON.toJson(json, writer);
        } catch (IOException e) {
            DisableInteraction.LOGGER.error("Failed to save config file", e);
        }
    }

    /**
     * Reload configuration from file.
     */
    public void reload() {
        disabledBlocks.clear();
        whitelistMode = false;
        load();
        DisableInteraction.LOGGER.info("Configuration reloaded");
    }

    /**
     * Parse configuration from JSON.
     */
    private void parseConfig(JsonObject json) {
        if (json.has("whitelistMode")) {
            this.whitelistMode = json.get("whitelistMode").getAsBoolean();
        }

        if (json.has("disabledBlocks")) {
            JsonArray blocksArray = json.getAsJsonArray("disabledBlocks");
            Set<Identifier> blockIds = new HashSet<>();
            
            for (JsonElement element : blocksArray) {
                String idStr = element.getAsString();
                try {
                    Identifier id = new Identifier(idStr);
                    if (Registries.BLOCK.containsId(id)) {
                        blockIds.add(id);
                    } else {
                        DisableInteraction.LOGGER.warn("Unknown block in config: {}", idStr);
                    }
                } catch (Exception e) {
                    DisableInteraction.LOGGER.warn("Invalid block identifier in config: {}", idStr);
                }
            }
            
            disabledBlocks.setAll(blockIds);
        }
    }

    /**
     * Serialize configuration to JSON.
     */
    private JsonObject serializeConfig() {
        JsonObject json = new JsonObject();
        json.addProperty("whitelistMode", whitelistMode);

        JsonArray blocksArray = new JsonArray();
        for (Identifier id : disabledBlocks.getAll()) {
            blocksArray.add(id.toString());
        }
        json.add("disabledBlocks", blocksArray);

        // Add comment/documentation
        json.addProperty("_comment", "Add block identifiers to disabledBlocks to disable their right-click interactions. " +
                "Set whitelistMode to true to invert the list (only allow listed blocks).");

        return json;
    }
}