package de.enderchestguard;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.UUID;

/**
 * Listens to block events for Ender Chests.
 */
public class EnderChestListener implements Listener {

    private final EnderChestGuard plugin;

    public EnderChestListener(EnderChestGuard plugin) {
        this.plugin = plugin;
    }

    /** When an Ender Chest is placed → save owner */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (block.getType() != Material.ENDER_CHEST) return;
        plugin.getPlacementTracker().registerPlacement(block.getLocation(), event.getPlayer().getUniqueId());
    }

    /** When an Ender Chest is broken → check ownership */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.ENDER_CHEST) return;

        Player player = event.getPlayer();

        // Allow players with bypass permission
        if (player.hasPermission("enderchestguard.bypass")) return;

        UUID owner = plugin.getPlacementTracker().getOwner(block.getLocation());

        // No owner tracked → chest was placed before plugin or by other means → anyone can break it
        if (owner == null) {
            plugin.getPlacementTracker().removePlacement(block.getLocation());
            return;
        }

        // Own chest → allow and remove from tracking
        if (owner.equals(player.getUniqueId())) {
            plugin.getPlacementTracker().removePlacement(block.getLocation());
            return;
        }

        // Breaking someone else's chest!
        boolean dropOnViolation = plugin.getConfig().getBoolean("drop-on-violation", false);
        event.setCancelled(!dropOnViolation);

        boolean banned = plugin.getViolationManager().addViolation(player);

        if (!banned && dropOnViolation) {
            plugin.getPlacementTracker().removePlacement(block.getLocation());
        }

        int violations = plugin.getViolationManager().getViolations(player.getUniqueId());
        plugin.getLogger().info(player.getName() + " broke someone else's Ender Chest! " +
                "Violation " + violations + "/" + plugin.getConfig().getInt("max-violations", 3) +
                " at " + block.getWorld().getName() +
                " X:" + block.getX() + " Y:" + block.getY() + " Z:" + block.getZ());
    }
}
