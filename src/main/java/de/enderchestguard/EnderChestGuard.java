package de.enderchestguard;

import org.bukkit.plugin.java.JavaPlugin;

public class EnderChestGuard extends JavaPlugin {

    private static EnderChestGuard instance;
    private ViolationManager violationManager;
    private PlacementTracker placementTracker;
    private AvoidManager avoidManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        placementTracker = new PlacementTracker(this);
        violationManager = new ViolationManager(this);
        avoidManager = new AvoidManager();

        getServer().getPluginManager().registerEvents(new EnderChestListener(this), this);
        getCommand("ecg").setExecutor(new EcgCommand(this));

        getLogger().info("EnderChestGuard enabled! Max violations: " + getConfig().getInt("max-violations", 3));
    }

    @Override
    public void onDisable() {
        if (placementTracker != null) placementTracker.saveData();
        if (violationManager != null) violationManager.saveData();
        getLogger().info("EnderChestGuard disabled.");
    }

    public static EnderChestGuard getInstance() { return instance; }
    public ViolationManager getViolationManager() { return violationManager; }
    public PlacementTracker getPlacementTracker() { return placementTracker; }
    public AvoidManager getAvoidManager() { return avoidManager; }
}
