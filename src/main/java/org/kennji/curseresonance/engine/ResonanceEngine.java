package org.kennji.curseresonance.engine;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.config.ConfigManager;
import org.kennji.curseresonance.model.ChainResult;
import org.kennji.curseresonance.resonance.Resonance;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class ResonanceEngine {

    private final CurseResonance plugin;
    private final ResonanceRegistry registry;
    private final ComboTracker comboTracker;
    private final ChainEngine chainEngine;

    private final Map<UUID, Set<String>> activeResonances = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastChatNotify = new ConcurrentHashMap<>();
    private final Map<UUID, Long> immunityEnd = new ConcurrentHashMap<>();
    private final Map<UUID, Long> antiPotionEnd = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> warnedAntiPotion = new ConcurrentHashMap<>();
    private final Map<UUID, ChainBonus> pendingChainBonus = new ConcurrentHashMap<>();
    private final Map<UUID, TimedDouble> bloodCurseReduction = new ConcurrentHashMap<>();
    private final Map<UUID, CursedArmorState> cursedArmorStates = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastResonanceDamageTime = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, List<BukkitTask>>> trackedTasks = new ConcurrentHashMap<>();
    private final Set<UUID> suppressedPlayers = ConcurrentHashMap.newKeySet();

    private BukkitTask cleanupTask;
    private BukkitTask equipmentTask;
    private BukkitTask activeTickTask;

    public ResonanceEngine(CurseResonance plugin, ResonanceRegistry registry, ComboTracker comboTracker, ChainEngine chainEngine) {
        this.plugin = plugin;
        this.registry = registry;
        this.comboTracker = comboTracker;
        this.chainEngine = chainEngine;
    }

    public void start() {
        ConfigManager cfg = plugin.getConfigManager();
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, this::cleanup, 40L, cfg.getCleanupIntervalTicks());
        equipmentTask = Bukkit.getScheduler().runTaskTimer(plugin, this::evaluateEquipmentAll, 20L, cfg.getEquipmentCheckIntervalTicks());
        if (cfg.isRepeatWhileActiveEnabled()) {
            activeTickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickActiveAll, cfg.getActiveTickIntervalTicks(), cfg.getActiveTickIntervalTicks());
        }
    }

    public void reload() {
        stop();
        registry.registerDefaults(plugin);
        chainEngine.load();
        start();
    }

    public void stop() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
        if (equipmentTask != null) {
            equipmentTask.cancel();
            equipmentTask = null;
        }
        if (activeTickTask != null) {
            activeTickTask.cancel();
            activeTickTask = null;
        }
        trackedTasks.values().forEach(map -> map.values().forEach(list -> list.forEach(BukkitTask::cancel)));
        trackedTasks.clear();
        activeResonances.clear();
        suppressedPlayers.clear();
    }

    public void evaluate(Player player, boolean includeEquipment) {
        if (player == null || !player.isOnline() || player.isDead()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (!suppressedPlayers.add(uuid)) {
            return;
        }
        try {
            evaluateInternal(player, uuid, includeEquipment);
        } finally {
            suppressedPlayers.remove(uuid);
        }
    }

    private void evaluateEquipmentAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isDead()) {
                evaluate(player, true);
            }
        }
    }

    private void tickActiveAll() {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isRepeatWhileActiveEnabled()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline() || player.isDead()) {
                continue;
            }
            UUID uuid = player.getUniqueId();
            Set<String> active = activeResonances.get(uuid);
            if (active == null || active.isEmpty()) {
                continue;
            }
            if (!cfg.isWorldAllowed(player.getWorld().getName())
                    || hasExplicitBypass(player)
                    || hasAntiPotion(uuid)
                    || !plugin.getWorldGuardHook().isResonanceAllowed(player)) {
                deactivateAll(player);
                continue;
            }
            if (!suppressedPlayers.add(uuid)) {
                continue;
            }
            try {
                List<String> keys = new ArrayList<>(active);
                for (String key : keys) {
                    Resonance resonance = registry.get(key);
                    if (resonance == null || !resonance.isEnabled() || !resonance.canActivate(player)) {
                        deactivate(player, key);
                        continue;
                    }
                    int combo = comboTracker.getCurrent(uuid, key);
                    double wgMultiplier = plugin.getWorldGuardHook().getDamageMultiplier(player);
                    double damageMult = (cfg.isComboEnabled() ? 1.0 + (combo - 1) * cfg.getComboDamagePerStack() : 1.0) * wgMultiplier;
                    double durationMult = cfg.isComboEnabled() ? 1.0 + (combo - 1) * cfg.getComboDurationPerStack() : 1.0;
                    resonance.apply(player, new ResonanceContext(combo, damageMult, durationMult));
                    plugin.getDisplayService().markActive(player, key);
                }
            } catch (Exception ex) {
                if (cfg.isDebug()) {
                    plugin.getLogger().warning("Error ticking active resonances for " + player.getName() + ": " + ex.getMessage());
                }
            } finally {
                suppressedPlayers.remove(uuid);
            }
        }
    }

    private void evaluateInternal(Player player, UUID uuid, boolean includeEquipment) {
        ConfigManager cfg = plugin.getConfigManager();

        if (!cfg.isWorldAllowed(player.getWorld().getName())
                || hasExplicitBypass(player)
                || hasAntiPotion(uuid)
                || !plugin.getWorldGuardHook().isResonanceAllowed(player)) {
            deactivateAll(player);
            return;
        }

        Set<String> active = activeResonances.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet());
        List<String> toDeactivate = new ArrayList<>();

        for (String activeKey : active) {
            Resonance resonance = registry.get(activeKey);
            if (resonance == null || !resonance.isEnabled() || !resonance.canActivate(player)) {
                toDeactivate.add(activeKey);
            }
        }

        for (String key : toDeactivate) {
            deactivate(player, key);
        }

        Set<PotionEffectType> playerEffects = new HashSet<>();
        for (PotionEffect effect : player.getActivePotionEffects()) {
            playerEffects.add(effect.getType());
        }

        boolean immune = isImmune(uuid);
        int newlyActivated = 0;

        for (Resonance resonance : registry.getAll()) {
            if (!resonance.isEnabled()) {
                continue;
            }
            if (resonance.isEquipmentBased() && !includeEquipment) {
                continue;
            }

            String key = resonance.getKey();
            if (active.contains(key)) {
                continue;
            }
            if (!resonance.couldActivate(playerEffects) || !resonance.canActivate(player)) {
                continue;
            }
            if (immune || isOnCooldown(uuid, key)) {
                continue;
            }
            if (plugin.getCounterItemService().tryBlockWithSoulShield(player)) {
                continue;
            }

            int combo = comboTracker.increment(uuid, key);
            ChainBonus chainBonus = pendingChainBonus.remove(uuid);
            double wgMultiplier = plugin.getWorldGuardHook().getDamageMultiplier(player);
            double damageMult = (1.0 + (combo - 1) * cfg.getComboDamagePerStack())
                    * (chainBonus != null ? chainBonus.damageMultiplier : 1.0)
                    * wgMultiplier;
            double durationMult = (1.0 + (combo - 1) * cfg.getComboDurationPerStack())
                    * (chainBonus != null ? chainBonus.durationMultiplier : 1.0);

            if (!cfg.isComboEnabled()) {
                damageMult = (chainBonus != null ? chainBonus.damageMultiplier : 1.0) * wgMultiplier;
                durationMult = chainBonus != null ? chainBonus.durationMultiplier : 1.0;
            }

            ResonanceContext context = new ResonanceContext(combo, damageMult, durationMult);

            try {
                if (cfg.isDebug()) {
                    plugin.getLogger().info("Activating " + key + " on " + player.getName()
                            + " (combo=" + combo + ", dmgMult=" + String.format("%.2f", damageMult) + ")");
                }
                resonance.apply(player, context);
            } catch (Exception ex) {
                plugin.getLogger().warning("Failed to apply resonance " + key + ": " + ex.getMessage());
                continue;
            }

            active.add(key);
            setCooldown(uuid, key);
            newlyActivated++;

            plugin.getStatsService().recordReceived(uuid);
            plugin.getStatsService().recordCombo(uuid, combo);

            Player attacker = plugin.getPvPService().getLastAttacker(player);
            if (attacker != null && !attacker.equals(player)) {
                plugin.getStatsService().recordTriggered(attacker.getUniqueId(), key);
            }

            ChainResult chain = chainEngine.recordAndCheck(player, key);
            if (chain != null && cfg.isChainBonusAppliedToNext()) {
                pendingChainBonus.put(uuid, new ChainBonus(chain.damageMultiplier(), chain.durationMultiplier()));
            }

            plugin.getDisplayService().markActive(player, key);
            plugin.getDisplayService().showActivation(player, key, cfg.getResonanceBossBarColor(key));
            sendActivationChat(player, key);
        }

        if (newlyActivated > 0) {
            int totalActive = active.size();
            applyStackingBonus(player, totalActive);
            if (cfg.isImmunityEnabled()) {
                setImmunity(uuid);
            }
        }
    }

    private void deactivate(Player player, String key) {
        UUID uuid = player.getUniqueId();
        Set<String> active = activeResonances.get(uuid);
        if (active == null || !active.remove(key)) {
            return;
        }
        cancelTasks(uuid, key);
        Resonance resonance = registry.get(key);
        if (resonance != null) {
            resonance.onDeactivate(player);
        }
        plugin.getDisplayService().markInactive(player, key);

        if (plugin.getConfigManager().isChatNotificationEnabled()
                && plugin.getConfigManager().isDeactivationChatEnabled()) {
            String name = plugin.getMessageManager().getResonanceName(key);
            plugin.getMessageManager().send(player, "resonance.deactivated", Map.of("resonance", name));
        }
    }

    public void deactivateAll(Player player) {
        UUID uuid = player.getUniqueId();
        Set<String> active = activeResonances.get(uuid);
        if (active == null || active.isEmpty()) {
            return;
        }
        List<String> keys = new ArrayList<>(active);
        for (String key : keys) {
            deactivate(player, key);
        }
    }

    public void clearPlayerEffectsAndState(Player player) {
        UUID uuid = player.getUniqueId();
        deactivateAll(player);
        for (PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
            player.removePotionEffect(effect.getType());
        }
        bloodCurseReduction.remove(uuid);
        cursedArmorStates.remove(uuid);
        pendingChainBonus.remove(uuid);
        immunityEnd.remove(uuid);
        cooldowns.remove(uuid);
    }

    public void trackTask(UUID uuid, String resonanceKey, BukkitTask task) {
        trackedTasks.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(resonanceKey, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(task);
    }

    private void cancelTasks(UUID uuid, String resonanceKey) {
        Map<String, List<BukkitTask>> byKey = trackedTasks.get(uuid);
        if (byKey == null) {
            return;
        }
        List<BukkitTask> tasks = byKey.remove(resonanceKey);
        if (tasks != null) {
            synchronized (tasks) {
                tasks.forEach(BukkitTask::cancel);
                tasks.clear();
            }
        }
    }

    public void markResonanceDamage(UUID uuid, String resonanceKey) {
        lastResonanceDamageTime.put(uuid, System.currentTimeMillis());
    }

    public boolean diedRecentlyFromResonance(UUID uuid, long windowMs) {
        Long timestamp = lastResonanceDamageTime.get(uuid);
        return timestamp != null && System.currentTimeMillis() - timestamp <= windowMs;
    }

    public void setBloodCurse(UUID uuid, double reduction, long durationMs) {
        double clamped = Math.max(0.0, Math.min(0.95, reduction));
        bloodCurseReduction.put(uuid, new TimedDouble(clamped, System.currentTimeMillis() + durationMs));
    }

    public double getBloodCurseReduction(UUID uuid) {
        TimedDouble state = bloodCurseReduction.get(uuid);
        if (state == null) {
            return 0.0;
        }
        if (System.currentTimeMillis() > state.expiresAt) {
            bloodCurseReduction.remove(uuid);
            return 0.0;
        }
        return state.value;
    }

    public void setCursedArmorState(UUID uuid, double thornsMultiplier, double damageTakenBonus, long durationMs) {
        cursedArmorStates.put(uuid, new CursedArmorState(
                Math.max(1.0, thornsMultiplier),
                Math.max(0.0, damageTakenBonus),
                System.currentTimeMillis() + durationMs
        ));
    }

    public void clearCursedArmorState(UUID uuid) {
        cursedArmorStates.remove(uuid);
    }

    public CursedArmorState getCursedArmorState(UUID uuid) {
        CursedArmorState state = cursedArmorStates.get(uuid);
        if (state == null) {
            return null;
        }
        if (System.currentTimeMillis() > state.expiresAt) {
            cursedArmorStates.remove(uuid);
            return null;
        }
        return state;
    }

    public boolean isImmune(UUID uuid) {
        Long end = immunityEnd.get(uuid);
        return end != null && System.currentTimeMillis() < end;
    }

    public long getImmunityRemainingMs(UUID uuid) {
        Long end = immunityEnd.get(uuid);
        return end == null ? 0L : Math.max(0L, end - System.currentTimeMillis());
    }

    private void setImmunity(UUID uuid) {
        long durationMs = plugin.getConfigManager().getImmunityDurationMs();
        immunityEnd.put(uuid, System.currentTimeMillis() + durationMs);
        if (plugin.getConfigManager().isImmunityNotify()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                plugin.getMessageManager().send(player, "immunity.activated",
                        Map.of("seconds", formatSeconds(durationMs)));
            }
        }
    }

    public void activateAntiPotion(Player player, long durationMs) {
        UUID uuid = player.getUniqueId();
        antiPotionEnd.put(uuid, System.currentTimeMillis() + durationMs);
        warnedAntiPotion.remove(uuid);
        deactivateAll(player);

        plugin.getMessageManager().send(player, "counter.anti-potion.activated",
                Map.of("duration", String.valueOf(durationMs / 1000L)));

        if (plugin.getConfigManager().isParticlesEnabled()) {
            Particle endRod = VersionCompat.resolveParticle("END_ROD", Particle.CRIT);
            player.getWorld().spawnParticle(endRod, player.getLocation().add(0, 1.0, 0), 16, 0.4, 0.5, 0.4, 0.04);
        }
        if (plugin.getConfigManager().isSoundsEnabled()) {
            Sound sound = VersionCompat.resolveSound("BLOCK_BEACON_ACTIVATE", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
            player.getWorld().playSound(player.getLocation(), sound, 0.6f * plugin.getConfigManager().getSoundVolumeMultiplier(), 1.3f);
        }
    }

    public boolean hasAntiPotion(UUID uuid) {
        Long end = antiPotionEnd.get(uuid);
        return end != null && System.currentTimeMillis() < end;
    }

    public long getAntiPotionRemainingMs(UUID uuid) {
        Long end = antiPotionEnd.get(uuid);
        return end == null ? 0L : Math.max(0L, end - System.currentTimeMillis());
    }

    private void applyStackingBonus(Player player, int activeCount) {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isStackingEnabled() || activeCount < cfg.getStackingMinResonances()) {
            return;
        }
        double rawPercent = (activeCount - 1) * cfg.getStackingBonusDamagePercent();
        double cappedPercent = Math.min(rawPercent, cfg.getStackingMaxBonusPercent());
        double wgMult = plugin.getWorldGuardHook().getDamageMultiplier(player);
        double damage = VersionCompat.getMaxHealth(player) * cappedPercent * wgMult;

        if (damage > 0.0 && !player.isDead()) {
            markResonanceDamage(player.getUniqueId(), "stacking");
            int previousNoDamageTicks = player.getNoDamageTicks();
            player.setNoDamageTicks(0);
            try {
                player.damage(damage);
            } finally {
                if (!player.isDead() && previousNoDamageTicks > 0) {
                    player.setNoDamageTicks(Math.max(player.getNoDamageTicks(), previousNoDamageTicks));
                }
            }
        }
        if (cfg.isStackingNotify() && cfg.isChatNotificationEnabled()) {
            plugin.getMessageManager().send(player, "stacking.activated", Map.of(
                    "count", String.valueOf(activeCount),
                    "bonus", String.valueOf(Math.round(cappedPercent * 100.0))
            ));
        }
    }

    private void sendActivationChat(Player player, String key) {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isChatNotificationEnabled()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long last = lastChatNotify.get(uuid);
        if (last != null && now - last < cfg.getChatCooldownMs()) {
            return;
        }
        lastChatNotify.put(uuid, now);
        String name = plugin.getMessageManager().getResonanceName(key);
        plugin.getMessageManager().send(player, "resonance.activated", Map.of("resonance", name));
    }

    private boolean isOnCooldown(UUID uuid, String key) {
        Map<String, Long> playerCooldowns = cooldowns.get(uuid);
        if (playerCooldowns == null) {
            return false;
        }
        Long last = playerCooldowns.get(key);
        if (last == null) {
            return false;
        }
        return System.currentTimeMillis() - last < plugin.getConfigManager().getResonanceCooldownMs(key);
    }

    private void setCooldown(UUID uuid, String key) {
        cooldowns.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>()).put(key, System.currentTimeMillis());
    }

    private boolean hasExplicitBypass(Player player) {
        return player.isPermissionSet("curseresonance.bypass") && player.hasPermission("curseresonance.bypass");
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        comboTracker.cleanup();
        chainEngine.cleanup();
        plugin.getPvPService().cleanup();

        immunityEnd.entrySet().removeIf(e -> e.getValue() <= now);
        bloodCurseReduction.entrySet().removeIf(e -> e.getValue().expiresAt <= now);
        cursedArmorStates.entrySet().removeIf(e -> e.getValue().expiresAt <= now);
        lastResonanceDamageTime.entrySet().removeIf(e -> now - e.getValue() > 15000L);

        long warnThresholdMs = Math.max(1L, plugin.getConfigManager().raw().getLong("counter-items.anti-potion.warning-seconds", 5L)) * 1000L;
        antiPotionEnd.entrySet().removeIf(entry -> {
            UUID uuid = entry.getKey();
            long remaining = entry.getValue() - now;
            if (remaining <= 0L) {
                warnedAntiPotion.remove(uuid);
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    plugin.getMessageManager().send(player, "counter.anti-potion.expired");
                }
                return true;
            }
            if (remaining <= warnThresholdMs) {
                Set<UUID> warned = warnedAntiPotion.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet());
                if (warned.add(uuid)) {
                    Player player = Bukkit.getPlayer(uuid);
                    if (player != null && player.isOnline()) {
                        plugin.getMessageManager().send(player, "counter.anti-potion.warning",
                                Map.of("seconds", String.valueOf((long) Math.ceil(remaining / 1000.0))));
                    }
                }
            }
            return false;
        });
    }

    public void removePlayer(UUID uuid) {
        Map<String, List<BukkitTask>> byKey = trackedTasks.remove(uuid);
        if (byKey != null) {
            byKey.values().forEach(list -> list.forEach(BukkitTask::cancel));
        }
        activeResonances.remove(uuid);
        cooldowns.remove(uuid);
        lastChatNotify.remove(uuid);
        immunityEnd.remove(uuid);
        antiPotionEnd.remove(uuid);
        warnedAntiPotion.remove(uuid);
        pendingChainBonus.remove(uuid);
        bloodCurseReduction.remove(uuid);
        cursedArmorStates.remove(uuid);
        lastResonanceDamageTime.remove(uuid);
        suppressedPlayers.remove(uuid);
        comboTracker.removePlayer(uuid);
        chainEngine.removePlayer(uuid);
    }

    private String formatSeconds(long ms) {
        double seconds = ms / 1000.0;
        return seconds % 1.0 == 0.0 ? String.valueOf((long) seconds) : String.format("%.1f", seconds);
    }

    private record ChainBonus(double damageMultiplier, double durationMultiplier) {
    }

    private record TimedDouble(double value, long expiresAt) {
    }

    public record CursedArmorState(double thornsMultiplier, double damageTakenBonus, long expiresAt) {
    }
}
