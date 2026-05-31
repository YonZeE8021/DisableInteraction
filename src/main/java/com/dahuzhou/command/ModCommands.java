package com.dahuzhou.command;

import com.dahuzhou.DisableInteraction;
import com.dahuzhou.config.ModConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.block.Block;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.concurrent.CompletableFuture;

/**
 * Command registration for DisableInteraction mod.
 * Provides commands to manage disabled blocks at runtime.
 */
public class ModCommands {
    private static final String COMMAND_NAME = "disableinteraction";
    private static final String ALIAS = "di";

    /**
     * Register all commands.
     */
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, 
                                 CommandRegistryAccess registryAccess,
                                 CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal(COMMAND_NAME)
            .requires(source -> source.hasPermissionLevel(2))
            .then(CommandManager.literal("add")
                .then(CommandManager.argument("block", StringArgumentType.greedyString())
                    .suggests(ModCommands::suggestBlocks)
                    .executes(ModCommands::executeAdd)))
            .then(CommandManager.literal("remove")
                .then(CommandManager.argument("block", StringArgumentType.greedyString())
                    .suggests(ModCommands::suggestDisabledBlocks)
                    .executes(ModCommands::executeRemove)))
            .then(CommandManager.literal("toggle")
                .then(CommandManager.argument("block", StringArgumentType.greedyString())
                    .suggests(ModCommands::suggestBlocks)
                    .executes(ModCommands::executeToggle)))
            .then(CommandManager.literal("list")
                .executes(ModCommands::executeList))
            .then(CommandManager.literal("reload")
                .executes(ModCommands::executeReload))
            .then(CommandManager.literal("whitelist")
                .then(CommandManager.argument("enabled", BoolArgumentType.bool())
                    .executes(ModCommands::executeWhitelist)))
            .then(CommandManager.literal("help")
                .executes(ModCommands::executeHelp)));

        // Register alias
        dispatcher.register(CommandManager.literal(ALIAS)
            .requires(source -> source.hasPermissionLevel(2))
            .redirect(dispatcher.getRoot().getChild(COMMAND_NAME)));
    }

    private static CompletableFuture<Suggestions> suggestBlocks(CommandContext<ServerCommandSource> context,
                                                                 SuggestionsBuilder builder) {
        String input = builder.getRemaining().toLowerCase();
        
        for (Identifier id : Registries.BLOCK.getIds()) {
            String idStr = id.toString();
            if (idStr.toLowerCase().startsWith(input)) {
                builder.suggest(idStr);
            }
        }
        
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestDisabledBlocks(CommandContext<ServerCommandSource> context,
                                                                         SuggestionsBuilder builder) {
        String input = builder.getRemaining().toLowerCase();
        ModConfig config = ModConfig.getInstance();
        
        for (Identifier id : config.getDisabledBlocks().getAll()) {
            String idStr = id.toString();
            if (idStr.toLowerCase().startsWith(input)) {
                builder.suggest(idStr);
            }
        }
        
        return builder.buildFuture();
    }

    private static int executeAdd(CommandContext<ServerCommandSource> context) {
        String blockIdStr = StringArgumentType.getString(context, "block");
        ServerCommandSource source = context.getSource();
        
        try {
            Identifier blockId = new Identifier(blockIdStr);
            
            if (!Registries.BLOCK.containsId(blockId)) {
                source.sendError(Text.literal("Unknown block: " + blockIdStr));
                return 0;
            }
            
            ModConfig config = ModConfig.getInstance();
            boolean added = config.getDisabledBlocks().add(blockId);
            
            if (added) {
                config.save();
                source.sendFeedback(() -> Text.literal("Added ")
                    .append(Text.literal(blockIdStr).formatted(Formatting.YELLOW))
                    .append(" to disabled blocks"), true);
                return 1;
            } else {
                source.sendError(Text.literal("Block is already disabled: " + blockIdStr));
                return 0;
            }
        } catch (Exception e) {
            source.sendError(Text.literal("Invalid block identifier: " + blockIdStr));
            return 0;
        }
    }

    private static int executeRemove(CommandContext<ServerCommandSource> context) {
        String blockIdStr = StringArgumentType.getString(context, "block");
        ServerCommandSource source = context.getSource();
        
        try {
            Identifier blockId = new Identifier(blockIdStr);
            ModConfig config = ModConfig.getInstance();
            boolean removed = config.getDisabledBlocks().remove(blockId);
            
            if (removed) {
                config.save();
                source.sendFeedback(() -> Text.literal("Removed ")
                    .append(Text.literal(blockIdStr).formatted(Formatting.YELLOW))
                    .append(" from disabled blocks"), true);
                return 1;
            } else {
                source.sendError(Text.literal("Block is not in disabled list: " + blockIdStr));
                return 0;
            }
        } catch (Exception e) {
            source.sendError(Text.literal("Invalid block identifier: " + blockIdStr));
            return 0;
        }
    }

    private static int executeToggle(CommandContext<ServerCommandSource> context) {
        String blockIdStr = StringArgumentType.getString(context, "block");
        ServerCommandSource source = context.getSource();
        
        try {
            Identifier blockId = new Identifier(blockIdStr);
            
            if (!Registries.BLOCK.containsId(blockId)) {
                source.sendError(Text.literal("Unknown block: " + blockIdStr));
                return 0;
            }
            
            ModConfig config = ModConfig.getInstance();
            boolean nowDisabled = config.getDisabledBlocks().toggle(blockId);
            config.save();
            
            if (nowDisabled) {
                source.sendFeedback(() -> Text.literal("Disabled interactions for: ")
                    .append(Text.literal(blockIdStr).formatted(Formatting.YELLOW)), true);
            } else {
                source.sendFeedback(() -> Text.literal("Enabled interactions for: ")
                    .append(Text.literal(blockIdStr).formatted(Formatting.YELLOW)), true);
            }
            return 1;
        } catch (Exception e) {
            source.sendError(Text.literal("Invalid block identifier: " + blockIdStr));
            return 0;
        }
    }

    private static int executeList(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ModConfig config = ModConfig.getInstance();
        
        var disabledBlocks = config.getDisabledBlocks().getAll();
        boolean whitelistMode = config.isWhitelistMode();
        
        source.sendFeedback(() -> Text.literal("=== Disabled Blocks ===")
            .formatted(Formatting.GOLD), false);
        
        source.sendFeedback(() -> Text.literal("Mode: ")
            .append(Text.literal(whitelistMode ? "Whitelist" : "Blacklist")
                .formatted(whitelistMode ? Formatting.GREEN : Formatting.RED)), false);
        
        source.sendFeedback(() -> Text.literal("Total: " + disabledBlocks.size())
            .formatted(Formatting.GRAY), false);
        
        if (disabledBlocks.isEmpty()) {
            source.sendFeedback(() -> Text.literal("(No blocks configured)")
                .formatted(Formatting.GRAY), false);
        } else {
            for (Identifier id : disabledBlocks) {
                source.sendFeedback(() -> Text.literal(" - ")
                    .append(Text.literal(id.toString()).formatted(Formatting.YELLOW)), false);
            }
        }
        
        return disabledBlocks.size();
    }

    private static int executeReload(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ModConfig.getInstance().reload();
        source.sendFeedback(() -> Text.literal("Configuration reloaded!")
            .formatted(Formatting.GREEN), true);
        return 1;
    }

    private static int executeWhitelist(CommandContext<ServerCommandSource> context) {
        boolean enabled = BoolArgumentType.getBool(context, "enabled");
        ServerCommandSource source = context.getSource();
        ModConfig config = ModConfig.getInstance();
        
        config.setWhitelistMode(enabled);
        source.sendFeedback(() -> Text.literal("Whitelist mode ")
            .append(Text.literal(enabled ? "enabled" : "disabled")
                .formatted(enabled ? Formatting.GREEN : Formatting.RED)), true);
        
        return 1;
    }

    private static int executeHelp(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        
        source.sendFeedback(() -> Text.literal("=== DisableInteraction Commands ===")
            .formatted(Formatting.GOLD), false);
        
        source.sendFeedback(() -> Text.literal("/" + COMMAND_NAME + " add <block>")
            .append(Text.literal(" - Add block to disabled list").formatted(Formatting.GRAY)), false);
        
        source.sendFeedback(() -> Text.literal("/" + COMMAND_NAME + " remove <block>")
            .append(Text.literal(" - Remove block from disabled list").formatted(Formatting.GRAY)), false);
        
        source.sendFeedback(() -> Text.literal("/" + COMMAND_NAME + " toggle <block>")
            .append(Text.literal(" - Toggle block's disabled state").formatted(Formatting.GRAY)), false);
        
        source.sendFeedback(() -> Text.literal("/" + COMMAND_NAME + " list")
            .append(Text.literal(" - List all disabled blocks").formatted(Formatting.GRAY)), false);
        
        source.sendFeedback(() -> Text.literal("/" + COMMAND_NAME + " reload")
            .append(Text.literal(" - Reload configuration from file").formatted(Formatting.GRAY)), false);
        
        source.sendFeedback(() -> Text.literal("/" + COMMAND_NAME + " whitelist <true|false>")
            .append(Text.literal(" - Toggle whitelist mode").formatted(Formatting.GRAY)), false);
        
        return 1;
    }
}