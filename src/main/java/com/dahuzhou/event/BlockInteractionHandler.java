package com.dahuzhou.event;

import com.dahuzhou.DisableInteraction;
import com.dahuzhou.config.ModConfig;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Event handler for block interactions.
 * Intercepts right-click interactions on blocks and prevents them if configured.
 */
public class BlockInteractionHandler implements UseBlockCallback {

    /**
     * Initialize and register the event handler.
     */
    public static void init() {
        BlockInteractionHandler handler = new BlockInteractionHandler();
        UseBlockCallback.EVENT.register(handler);
        DisableInteraction.LOGGER.info("Block interaction handler registered");
    }

    @Override
    public ActionResult interact(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        if (world.isClient) {
            return ActionResult.PASS;
        }

        BlockPos pos = hitResult.getBlockPos();
        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();

        ModConfig config = ModConfig.getInstance();
        if (config.getDisabledBlocks().isDisabled(block, config.isWhitelistMode())) {
            if (DisableInteraction.LOGGER.isDebugEnabled()) {
                DisableInteraction.LOGGER.debug("Blocked interaction with {} at {} (hand: {})",
                    block.getName().getString(), pos, hand);
            }
            return ActionResult.FAIL;
        }

        return ActionResult.PASS;
    }
}