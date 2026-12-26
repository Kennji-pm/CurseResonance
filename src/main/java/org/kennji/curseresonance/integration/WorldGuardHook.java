package org.kennji.curseresonance.integration;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.kennji.curseresonance.CurseResonance;

public final class WorldGuardHook {

    private final CurseResonance plugin;
    private boolean enabled;

    public WorldGuardHook(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public static void registerFlagsOnLoad(CurseResonance plugin) {
        if (plugin.getServer().getPluginManager().getPlugin("WorldGuard") == null) {
            return;
        }
        try {
            boolean ok = WorldGuardBridge.registerFlags();
            if (ok) {
                plugin.getLogger().info("Registered WorldGuard flags: "
                        + WorldGuardBridge.RESONANCE_FLAG_NAME + ", "
                        + WorldGuardBridge.DAMAGE_MULTIPLIER_FLAG_NAME);
            } else {
                plugin.getLogger().warning("WorldGuard flags conflicted with existing registrations.");
            }
        } catch (NoClassDefFoundError | Exception ex) {
            plugin.getLogger().warning("Failed to register WorldGuard flags: " + ex.getMessage());
        }
    }

    public void init() {
        Plugin worldGuard = plugin.getServer().getPluginManager().getPlugin("WorldGuard");
        if (worldGuard == null || !worldGuard.isEnabled()) {
            enabled = false;
            return;
        }
        try {
            enabled = WorldGuardBridge.isAvailable();
            if (enabled) {
                plugin.getLogger().info("WorldGuard hook enabled.");
            } else {
                plugin.getLogger().warning("WorldGuard detected, but custom flags are unavailable.");
            }
        } catch (NoClassDefFoundError | Exception ex) {
            enabled = false;
            plugin.getLogger().warning("WorldGuard hook disabled: " + ex.getMessage());
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isResonanceAllowed(Player player) {
        if (!enabled) {
            return true;
        }
        try {
            return WorldGuardBridge.isResonanceAllowed(player);
        } catch (NoClassDefFoundError | Exception ex) {
            return true;
        }
    }

    public double getDamageMultiplier(Player player) {
        if (!enabled) {
            return 1.0;
        }
        try {
            return WorldGuardBridge.getDamageMultiplier(player);
        } catch (NoClassDefFoundError | Exception ex) {
            return 1.0;
        }
    }
}
