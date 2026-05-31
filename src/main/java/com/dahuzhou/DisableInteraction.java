package com.dahuzhou;

import com.dahuzhou.command.ModCommands;
import com.dahuzhou.config.ModConfig;
import com.dahuzhou.event.BlockInteractionHandler;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entry point for DisableInteraction mod.
 * This mod allows server administrators to disable right-click interactions
 * on specific blocks through configuration and commands.
 */
public class DisableInteraction implements DedicatedServerModInitializer {
	public static final String MOD_ID = "disableinteraction";

	// Logger for the mod
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeServer() {
		LOGGER.info("Initializing DisableInteraction v1.0.0");

		// Initialize configuration system
		ModConfig.init();
		LOGGER.info("Configuration system initialized");

		// Register event handlers
		BlockInteractionHandler.init();

		// Register commands
		CommandRegistrationCallback.EVENT.register(ModCommands::register);
		LOGGER.info("Commands registered");

		LOGGER.info("DisableInteraction mod initialized successfully");
	}
}