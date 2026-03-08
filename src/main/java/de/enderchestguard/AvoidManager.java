package de.enderchestguard;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages players who are temporarily allowed to break any Ender Chest.
 */
public class AvoidManager {

    // UUID → System.currentTimeMillis() when bypass expires
    private final Map<UUID, Long> avoidPlayers = new HashMap<>();

    /**
     * Grants a player bypass for the given duration.
     * @param uuid       Player UUID
     * @param durationMs Duration in milliseconds
     */
    public void addAvoid(UUID uuid, long durationMs) {
        avoidPlayers.put(uuid, System.currentTimeMillis() + durationMs);
    }

    /**
     * Returns true if the player currently has an active bypass.
     */
    public boolean isAvoiding(UUID uuid) {
        Long expiry = avoidPlayers.get(uuid);
        if (expiry == null) return false;
        if (System.currentTimeMillis() >= expiry) {
            avoidPlayers.remove(uuid);
            return false;
        }
        return true;
    }

    /**
     * Returns the remaining time in milliseconds, or 0 if not active.
     */
    public long getRemainingMs(UUID uuid) {
        Long expiry = avoidPlayers.get(uuid);
        if (expiry == null) return 0;
        long remaining = expiry - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    /** Removes the bypass for a player. */
    public void removeAvoid(UUID uuid) {
        avoidPlayers.remove(uuid);
    }

    /**
     * Parses a time string like "30s", "10m", "2h" into milliseconds.
     * Returns -1 if the format is invalid.
     */
    public static long parseTime(String input) {
        if (input == null || input.isEmpty()) return -1;
        try {
            char unit = Character.toLowerCase(input.charAt(input.length() - 1));
            long value = Long.parseLong(input.substring(0, input.length() - 1));
            if (value <= 0) return -1;
            return switch (unit) {
                case 's' -> value * 1000L;
                case 'm' -> value * 60_000L;
                case 'h' -> value * 3_600_000L;
                default  -> -1;
            };
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Formats milliseconds into a readable string like "1h 30m 10s". */
    public static String formatTime(long ms) {
        long seconds = ms / 1000;
        long hours   = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs    = seconds % 60;

        StringBuilder sb = new StringBuilder();
        if (hours > 0)   sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        sb.append(secs).append("s");
        return sb.toString().trim();
    }
}
