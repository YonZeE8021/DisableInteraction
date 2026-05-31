package com.dahuzhou.config;

import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry for managing disabled blocks.
 * Uses ConcurrentHashMap for thread-safe read/write operations.
 */
public class DisabledBlocks {
    private final Set<Identifier> disabledBlocks;
    private final Object saveLock = new Object();

    public DisabledBlocks() {
        this.disabledBlocks = ConcurrentHashMap.newKeySet();
    }

    /**
     * Check if a block's right-click interaction should be disabled.
     * 
     * @param block The block to check
     * @param whitelistMode If true, invert the check (whitelist mode)
     * @return true if interaction should be blocked
     */
    public boolean isDisabled(Block block, boolean whitelistMode) {
        Identifier id = Registries.BLOCK.getId(block);
        boolean inList = disabledBlocks.contains(id);
        return whitelistMode != inList; // XOR operation
    }

    /**
     * Check if a block is in the disabled list (without considering whitelist mode).
     */
    public boolean contains(Block block) {
        Identifier id = Registries.BLOCK.getId(block);
        return disabledBlocks.contains(id);
    }

    /**
     * Check if an identifier is in the disabled list.
     */
    public boolean contains(Identifier id) {
        return disabledBlocks.contains(id);
    }

    /**
     * Add a block to the disabled list.
     * 
     * @param id The block identifier
     * @return true if added, false if already present
     */
    public boolean add(Identifier id) {
        boolean added = disabledBlocks.add(id);
        if (added) {
            synchronized (saveLock) {
                // Trigger save after modification
            }
        }
        return added;
    }

    /**
     * Add a block to the disabled list.
     */
    public boolean add(Block block) {
        Identifier id = Registries.BLOCK.getId(block);
        return add(id);
    }

    /**
     * Remove a block from the disabled list.
     * 
     * @param id The block identifier
     * @return true if removed, false if not present
     */
    public boolean remove(Identifier id) {
        boolean removed = disabledBlocks.remove(id);
        if (removed) {
            synchronized (saveLock) {
                // Trigger save after modification
            }
        }
        return removed;
    }

    /**
     * Remove a block from the disabled list.
     */
    public boolean remove(Block block) {
        Identifier id = Registries.BLOCK.getId(block);
        return remove(id);
    }

    /**
     * Toggle a block's presence in the list.
     * 
     * @param id The block identifier
     * @return true if block is now in the list, false if removed
     */
    public boolean toggle(Identifier id) {
        if (disabledBlocks.contains(id)) {
            remove(id);
            return false;
        } else {
            add(id);
            return true;
        }
    }

    /**
     * Toggle a block's presence in the list.
     */
    public boolean toggle(Block block) {
        Identifier id = Registries.BLOCK.getId(block);
        return toggle(id);
    }

    /**
     * Replace all entries in the list.
     */
    public void setAll(Set<Identifier> ids) {
        disabledBlocks.clear();
        disabledBlocks.addAll(ids);
    }

    /**
     * Get all disabled block identifiers.
     */
    public Set<Identifier> getAll() {
        return Collections.unmodifiableSet(disabledBlocks);
    }

    /**
     * Clear all disabled blocks.
     */
    public void clear() {
        disabledBlocks.clear();
    }

    /**
     * Get the number of disabled blocks.
     */
    public int size() {
        return disabledBlocks.size();
    }
}