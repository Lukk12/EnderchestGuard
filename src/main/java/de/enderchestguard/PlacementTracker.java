package de.enderchestguard;

import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks which player placed which Ender Chest.
 */
public class PlacementTracker {

    private final EnderChestGuard plugin;
    private final File dataFile;
    private FileConfiguration dataConfig;

    // Key: "world,x,y,z" → Value: UUID of the placer
    private final Map<String, UUID> placedChests = new HashMap<>();

    public PlacementTracker(EnderChestGuard plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "placements.yml");
        loadData();
    }

    /** Registers a newly placed Ender Chest */
    public void registerPlacement(Location location, UUID playerUUID) {
        placedChests.put(locationToKey(location), playerUUID);
    }

    /** Returns the UUID of the owner, or null if unknown */
    public UUID getOwner(Location location) {
        return placedChests.get(locationToKey(location));
    }

    /** Removes an Ender Chest from tracking (after it is broken) */
    public void removePlacement(Location location) {
        placedChests.remove(locationToKey(location));
    }

    /** Returns true if the chest was placed by a different player */
    public boolean isOwnedByOther(Location location, UUID breakerUUID) {
        UUID owner = getOwner(location);
        // Unknown owner = placed before plugin was installed → treat as foreign
        if (owner == null) return true;
        return !owner.equals(breakerUUID);
    }

    private String locationToKey(Location loc) {
        return loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    public void loadData() {
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create placements.yml: " + e.getMessage());
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        placedChests.clear();

        if (dataConfig.contains("placements")) {
            for (String key : dataConfig.getConfigurationSection("placements").getKeys(false)) {
                String uuidStr = dataConfig.getString("placements." + key);
                if (uuidStr != null) {
                    try {
                        placedChests.put(key.replace("_", ","), UUID.fromString(uuidStr));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        }
        plugin.getLogger().info("PlacementTracker: " + placedChests.size() + " Ender Chests loaded.");
    }

    public void saveData() {
        dataConfig = new YamlConfiguration();
        for (Map.Entry<String, UUID> entry : placedChests.entrySet()) {
            String safeKey = entry.getKey().replace(",", "_");
            dataConfig.set("placements." + safeKey, entry.getValue().toString());
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save placements.yml: " + e.getMessage());
        }
    }
}
