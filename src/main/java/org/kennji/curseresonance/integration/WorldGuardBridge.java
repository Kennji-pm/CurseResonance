package org.kennji.curseresonance.integration;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.DoubleFlag;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.entity.Player;

final class WorldGuardBridge {

    static final String RESONANCE_FLAG_NAME = "cr-resonance";
    static final String DAMAGE_MULTIPLIER_FLAG_NAME = "cr-damage-multiplier";

    private static StateFlag resonanceFlag;
    private static DoubleFlag damageMultiplierFlag;

    private WorldGuardBridge() {
    }

    static boolean registerFlags() {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        resonanceFlag = registerStateFlag(registry, RESONANCE_FLAG_NAME, true);
        damageMultiplierFlag = registerDoubleFlag(registry, DAMAGE_MULTIPLIER_FLAG_NAME);
        return resonanceFlag != null && damageMultiplierFlag != null;
    }

    static boolean isAvailable() {
        return WorldGuard.getInstance() != null && resonanceFlag != null;
    }

    static boolean isResonanceAllowed(Player player) {
        if (resonanceFlag == null) {
            return true;
        }
        LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        ApplicableRegionSet regions = queryRegions(player);
        return regions.testState(localPlayer, resonanceFlag);
    }

    static double getDamageMultiplier(Player player) {
        if (damageMultiplierFlag == null) {
            return 1.0;
        }
        LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        ApplicableRegionSet regions = queryRegions(player);
        Double value = regions.queryValue(localPlayer, damageMultiplierFlag);
        if (value == null || Double.isNaN(value) || Double.isInfinite(value)) {
            return 1.0;
        }
        return Math.max(0.0, value);
    }

    private static ApplicableRegionSet queryRegions(Player player) {
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();
        return query.getApplicableRegions(BukkitAdapter.adapt(player.getLocation()));
    }

    private static StateFlag registerStateFlag(FlagRegistry registry, String name, boolean defaultValue) {
        try {
            StateFlag flag = new StateFlag(name, defaultValue);
            registry.register(flag);
            return flag;
        } catch (FlagConflictException ex) {
            Flag<?> existing = registry.get(name);
            return existing instanceof StateFlag stateFlag ? stateFlag : null;
        }
    }

    private static DoubleFlag registerDoubleFlag(FlagRegistry registry, String name) {
        try {
            DoubleFlag flag = new DoubleFlag(name);
            registry.register(flag);
            return flag;
        } catch (FlagConflictException ex) {
            Flag<?> existing = registry.get(name);
            return existing instanceof DoubleFlag doubleFlag ? doubleFlag : null;
        }
    }
}
