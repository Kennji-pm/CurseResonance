package org.kennji.curseresonance.listener;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.resonance.Resonance;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EffectListener implements Listener {

    private final CurseResonance plugin;
    private final Map<UUID, BukkitTask> pendingChecks = new ConcurrentHashMap<>();

    public EffectListener(CurseResonance plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        PotionEffectType modified = event.getModifiedType();
        if (!isRelevant(modified)) {
            return;
        }

        UUID uuid = player.getUniqueId();
        BukkitTask existing = pendingChecks.remove(uuid);
        if (existing != null) {
            existing.cancel();
        }

        long delay = plugin.getConfigManager().getCheckDelayTicks();
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pendingChecks.remove(uuid);
            if (player.isOnline()) {
                plugin.getResonanceEngine().evaluate(player, false);
            }
        }, delay);
        pendingChecks.put(uuid, task);
    }

    private boolean isRelevant(PotionEffectType type) {
        if (type == null) {
            return false;
        }
        if (type.equals(PotionEffectType.FIRE_RESISTANCE)) {
            return true;
        }
        Set<PotionEffectType> relevant = new HashSet<>();
        for (Resonance resonance : plugin.getResonanceRegistry().getAll()) {
            relevant.addAll(resonance.getRequiredEffects());
        }
        return relevant.contains(type);
    }

    public void cleanup() {
        pendingChecks.values().forEach(BukkitTask::cancel);
        pendingChecks.clear();
    }

    public void removePlayer(UUID uuid) {
        BukkitTask task = pendingChecks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }
}
