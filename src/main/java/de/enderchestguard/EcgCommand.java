package de.enderchestguard;

import org.bukkit.Bukkit;
import org.bukkit.BanList;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Admin command: /ecg <reset|info|avoid> <player> [time]
 */
public class EcgCommand implements CommandExecutor, TabCompleter {

    private final EnderChestGuard plugin;

    public EcgCommand(EnderChestGuard plugin) {
        this.plugin = plugin;
        plugin.getCommand("ecg").setTabCompleter(this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("enderchestguard.admin")) {
            sender.sendMessage("§cYou do not have permission to use this command.");
            return true;
        }

        if (args.length < 1) {
            sendHelp(sender);
            return true;
        }

        String subCmd = args[0].toLowerCase();

        // /ecg avoid <player> <time>
        if (subCmd.equals("avoid")) {
            if (args.length < 3) {
                sender.sendMessage("§6[EnderChestGuard] §eUsage: /ecg avoid <player> <time>");
                sender.sendMessage("§7Time format: §e30s §7/ §e10m §7/ §e2h");
                return true;
            }

            String targetName = args[1];
            String timeArg = args[2];

            @SuppressWarnings("deprecation")
            OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);
            if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
                sender.sendMessage("§cPlayer §e" + targetName + " §cnot found.");
                return true;
            }

            long durationMs = AvoidManager.parseTime(timeArg);
            if (durationMs < 0) {
                sender.sendMessage("§cInvalid time format! Use: §e30s§c, §e10m§c, §e2h");
                return true;
            }

            plugin.getAvoidManager().addAvoid(target.getUniqueId(), durationMs);
            String formatted = AvoidManager.formatTime(durationMs);

            sender.sendMessage("§a[EnderChestGuard] §e" + target.getName()
                    + " §acan now break any Ender Chest for §e" + formatted + "§a.");

            // Notify the player if online
            if (target.isOnline()) {
                Player onlineTarget = (Player) target;
                onlineTarget.sendMessage("§a[EnderChestGuard] §eYou can now break any Ender Chest for §b"
                        + formatted + "§e.");
            }

            // Auto-remove message when time expires
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!plugin.getAvoidManager().isAvoiding(target.getUniqueId())) {
                    if (target.isOnline()) {
                        ((Player) target).sendMessage("§c[EnderChestGuard] §eYour Ender Chest bypass has expired.");
                    }
                }
            }, durationMs / 50); // ticks = ms / 50

            return true;
        }

        // All other subcommands require <player>
        if (args.length < 2) {
            sendHelp(sender);
            return true;
        }

        String targetName = args[1];

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);
        if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            sender.sendMessage("§cPlayer §e" + targetName + " §cnot found.");
            return true;
        }

        UUID uuid = target.getUniqueId();

        switch (subCmd) {
            case "reset" -> {
                plugin.getViolationManager().resetViolations(uuid);
                if (Bukkit.getBanList(BanList.Type.NAME).isBanned(target.getName())) {
                    Bukkit.getBanList(BanList.Type.NAME).pardon(target.getName());
                    sender.sendMessage("§a[EnderChestGuard] Ban for §e" + targetName + " §ahas been lifted.");
                }
                sender.sendMessage("§a[EnderChestGuard] Violations for §e" + targetName + " §ahave been reset.");
            }
            case "info" -> {
                int violations = plugin.getViolationManager().getViolations(uuid);
                int maxViolations = plugin.getConfig().getInt("max-violations", 3);
                boolean isBanned = Bukkit.getBanList(BanList.Type.NAME).isBanned(target.getName());
                boolean isAvoiding = plugin.getAvoidManager().isAvoiding(uuid);
                long remainingMs = plugin.getAvoidManager().getRemainingMs(uuid);

                sender.sendMessage("§6[EnderChestGuard] §eInfo for §b" + targetName + "§e:");
                sender.sendMessage("  §7Violations: §c" + violations + "§7/§c" + maxViolations);
                sender.sendMessage("  §7Banned: " + (isBanned ? "§cYes" : "§aNo"));
                sender.sendMessage("  §7Bypass active: " + (isAvoiding
                        ? "§aYes §7(§e" + AvoidManager.formatTime(remainingMs) + " §7remaining)"
                        : "§cNo"));
            }
            default -> sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6[EnderChestGuard] §eCommands:");
        sender.sendMessage("  §7/ecg reset <player> §8- §fReset violations & unban");
        sender.sendMessage("  §7/ecg info <player> §8- §fShow violation info");
        sender.sendMessage("  §7/ecg avoid <player> <time> §8- §fAllow breaking any Ender Chest temporarily");
        sender.sendMessage("  §7Time format: §e30s §7/ §e10m §7/ §e2h");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("enderchestguard.admin")) return new ArrayList<>();

        if (args.length == 1) return Arrays.asList("reset", "info", "avoid");

        if (args.length == 2) {
            List<String> players = new ArrayList<>();
            Bukkit.getOnlinePlayers().forEach(p -> players.add(p.getName()));
            return players;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("avoid")) {
            return Arrays.asList("30s", "1m", "5m", "10m", "30m", "1h");
        }

        return new ArrayList<>();
    }
}
