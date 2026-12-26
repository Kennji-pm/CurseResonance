package org.kennji.curseresonance.service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.config.ConfigManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PvPService {

    private final CurseResonance plugin;
    private final Map<UUID, AttackRecord> lastAttackers = new ConcurrentHashMap<>();

    public PvPService(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void recordAttack(Player victim, Player attacker) {
        if (victim == null || attacker == null || victim.equals(attacker)) {
            return;
        }
        lastAttackers.put(victim.getUniqueId(), new AttackRecord(attacker.getUniqueId(), System.currentTimeMillis()));
    }

    public Player getLastAttacker(Player victim) {
        if (victim == null) {
            return null;
        }
        AttackRecord record = lastAttackers.get(victim.getUniqueId());
        if (record == null) {
            return null;
        }
        if (System.currentTimeMillis() - record.timestamp > plugin.getConfigManager().getAttackerExpireMs()) {
            lastAttackers.remove(victim.getUniqueId());
            return null;
        }
        Player attacker = Bukkit.getPlayer(record.attackerUuid);
        return attacker != null && attacker.isOnline() && !attacker.isDead() ? attacker : null;
    }

    public void applySharedDamage(Player victim, double victimDamage) {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isSharedDamageEnabled() || victimDamage <= 0.0) {
            return;
        }
        Player attacker = getLastAttacker(victim);
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        double shared = victimDamage * cfg.getSharedDamagePercent();
        if (shared <= 0.0) {
            return;
        }
        attacker.damage(shared);
        if (cfg.isSharedDamageNotify() && cfg.isChatNotificationEnabled()) {
            plugin.getMessageManager().send(attacker, "pvp.shared-damage",
                    Map.of("damage", String.format("%.1f", shared)));
        }
    }

    public void healAttacker(Player victim, double amount) {
        if (amount <= 0.0) {
            return;
        }
        Player attacker = getLastAttacker(victim);
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        double maxHealth = VersionCompat.getMaxHealth(attacker);
        attacker.setHealth(Math.min(maxHealth, attacker.getHealth() + amount));
    }

    public void executeKillBonus(Player victim, Player killer) {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isKillBonusEnabled() || killer == null) {
            return;
        }
        List<String> commands = cfg.getKillBonusCommands();
        for (String command : commands) {
            String parsed = command
                    .replace("{killer}", killer.getName())
                    .replace("{victim}", victim.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        long expire = plugin.getConfigManager().getAttackerExpireMs();
        lastAttackers.entrySet().removeIf(entry -> now - entry.getValue().timestamp > expire);
    }

    public void removePlayer(UUID uuid) {
        lastAttackers.remove(uuid);
        lastAttackers.entrySet().removeIf(entry -> entry.getValue().attackerUuid.equals(uuid));
    }

    private record AttackRecord(UUID attackerUuid, long timestamp) {
    }
}
