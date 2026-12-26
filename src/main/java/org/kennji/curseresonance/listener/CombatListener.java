package org.kennji.curseresonance.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceEngine;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CombatListener implements Listener {

    private final CurseResonance plugin;
    private final Set<UUID> reflecting = ConcurrentHashMap.newKeySet();

    public CombatListener(CurseResonance plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        ResonanceEngine.CursedArmorState armorState = plugin.getResonanceEngine().getCursedArmorState(victim.getUniqueId());
        if (armorState != null) {
            event.setDamage(event.getDamage() * (1.0 + armorState.damageTakenBonus()));
        }

        if (!(event.getDamager() instanceof Player attacker) || attacker.equals(victim)) {
            return;
        }

        plugin.getPvPService().recordAttack(victim, attacker);

        if (armorState != null && reflecting.add(victim.getUniqueId())) {
            try {
                double reflected = Math.max(0.5, event.getFinalDamage() * 0.15 * armorState.thornsMultiplier());
                attacker.damage(reflected, victim);
            } finally {
                reflecting.remove(victim.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRegainHealth(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        double reduction = plugin.getResonanceEngine().getBloodCurseReduction(player.getUniqueId());
        if (reduction > 0.0) {
            event.setAmount(event.getAmount() * (1.0 - reduction));
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        UUID victimId = victim.getUniqueId();
        boolean diedFromResonance = plugin.getResonanceEngine().diedRecentlyFromResonance(victimId, 8000L);
        Player killer = victim.getKiller();

        if (diedFromResonance) {
            plugin.getStatsService().recordDeathByResonance(victimId);
            if (killer != null) {
                plugin.getStatsService().recordKillWithResonance(killer.getUniqueId());
            }
        }

        if (killer != null) {
            plugin.getPvPService().executeKillBonus(victim, killer);
        }

        plugin.getResonanceEngine().deactivateAll(victim);
    }
}
