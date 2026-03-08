package de.enderchestguard;

import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.profile.PlayerProfile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages player violations and executes bans.
 */
public class ViolationManager {

    private final EnderChestGuard plugin;
    private final File dataFile;
    private final Map<UUID, Integer> violations = new HashMap<>();

    public ViolationManager(EnderChestGuard plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "violations.yml");
        loadData();
    }

    /**
     * Adds a violation and issues a warning or ban.
     * @return true if the player was banned
     */
    public boolean addViolation(Player player) {
        UUID uuid = player.getUniqueId();
        int current = violations.getOrDefault(uuid, 0) + 1;
        violations.put(uuid, current);
        saveData();

        int maxViolations = plugin.getConfig().getInt("max-violations", 3);

        if (current >= maxViolations) {
            violations.remove(uuid);
            saveData();
            banPlayer(player);
            return true;
        } else {
            String warnMsg = plugin.getConfig().getString("warning-messages." + current,
                    "&cWarning " + current + "/" + maxViolations + ": You broke someone else's Ender Chest!");
            player.sendMessage(colorize(warnMsg));
            return false;
        }
    }

    /**
     * Permanently bans the player (Paper 1.21.10+ compatible).
     */
    private void banPlayer(Player player) {
        String banMessage = plugin.getConfig().getString("ban-message",
                "You have been permanently banned!\nReason: Ender Chest theft");

        String lastWarn = plugin.getConfig().getString(
                "warning-messages." + plugin.getConfig().getInt("max-violations", 3),
                "&4BANNED: &cYou have been permanently banned for Ender Chest theft!");
        player.sendMessage(colorize(lastWarn));

        // Use ProfileBanList (required for Paper 1.21.10+)
        BanList<PlayerProfile> profileBanList = Bukkit.getBanList(BanList.Type.PROFILE);
        profileBanList.addBan(
                player.getPlayerProfile(),
                colorize(banMessage),
                (java.time.Instant) null,
                "EnderChestGuard"
        );

        player.kickPlayer(colorize(banMessage));

        plugin.getLogger().warning(player.getName() + " was banned for Ender Chest theft!");

        if (plugin.getConfig().getBoolean("broadcast-on-ban", true)) {
            String broadcastMsg = plugin.getConfig().getString("broadcast-message",
                    "&4[EnderChestGuard] &c{player} &4has been permanently banned for Ender Chest theft!");
            Bukkit.broadcastMessage(colorize(broadcastMsg.replace("{player}", player.getName())));
        }
    }

    public int getViolations(UUID uuid) {
        return violations.getOrDefault(uuid, 0);
    }

    public void resetViolations(UUID uuid) {
        violations.remove(uuid);
        saveData();
    }

    private String colorize(String msg) {
        return msg.replace("&", "§");
    }

    public void loadData() {
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create violations.yml: " + e.getMessage());
            }
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        violations.clear();
        if (config.contains("violations")) {
            for (String key : config.getConfigurationSection("violations").getKeys(false)) {
                try {
                    violations.put(UUID.fromString(key), config.getInt("violations." + key));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        plugin.getLogger().info("ViolationManager: " + violations.size() + " player records loaded.");
    }

    public void saveData() {
        FileConfiguration config = new YamlConfiguration();
        for (Map.Entry<UUID, Integer> entry : violations.entrySet()) {
            config.set("violations." + entry.getKey().toString(), entry.getValue());
        }
        try {
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save violations.yml: " + e.getMessage());
        }
    }
}
