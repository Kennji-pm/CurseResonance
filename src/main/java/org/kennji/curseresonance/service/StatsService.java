package org.kennji.curseresonance.service;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.model.PlayerStats;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StatsService {

    private final CurseResonance plugin;
    private final Map<UUID, PlayerStats> cache = new ConcurrentHashMap<>();
    private File statsFile;
    private FileConfiguration config;

    public StatsService(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void load() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        statsFile = new File(plugin.getDataFolder(), "stats.yml");
        if (!statsFile.exists()) {
            try {
                statsFile.createNewFile();
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not create stats.yml: " + ex.getMessage());
            }
        }
        config = YamlConfiguration.loadConfiguration(statsFile);
    }

    public void save() {
        if (config == null || statsFile == null) {
            return;
        }
        for (Map.Entry<UUID, PlayerStats> entry : cache.entrySet()) {
            String id = entry.getKey().toString();
            PlayerStats stats = entry.getValue();
            config.set(id + ".total-triggered", stats.getTotalTriggered());
            config.set(id + ".total-received", stats.getTotalReceived());
            config.set(id + ".max-combo", stats.getMaxCombo());
            config.set(id + ".kills-with-resonance", stats.getKillsWithResonance());
            config.set(id + ".deaths-by-resonance", stats.getDeathsByResonance());
            config.set(id + ".chains-triggered", stats.getChainsTriggered());
            for (Map.Entry<String, Integer> count : stats.getResonanceCounts().entrySet()) {
                config.set(id + ".resonances." + count.getKey(), count.getValue());
            }
        }
        try {
            config.save(statsFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save stats.yml: " + ex.getMessage());
        }
    }

    public PlayerStats get(UUID uuid) {
        return cache.computeIfAbsent(uuid, this::loadStats);
    }

    private PlayerStats loadStats(UUID uuid) {
        PlayerStats stats = new PlayerStats();
        if (config == null) {
            return stats;
        }
        String id = uuid.toString();
        if (!config.contains(id)) {
            return stats;
        }
        stats.setTotalTriggered(config.getInt(id + ".total-triggered", 0));
        stats.setTotalReceived(config.getInt(id + ".total-received", 0));
        stats.setMaxCombo(config.getInt(id + ".max-combo", 0));
        stats.setKillsWithResonance(config.getInt(id + ".kills-with-resonance", 0));
        stats.setDeathsByResonance(config.getInt(id + ".deaths-by-resonance", 0));
        stats.setChainsTriggered(config.getInt(id + ".chains-triggered", 0));

        ConfigurationSection resonances = config.getConfigurationSection(id + ".resonances");
        if (resonances != null) {
            for (String key : resonances.getKeys(false)) {
                stats.getResonanceCounts().put(key, resonances.getInt(key, 0));
            }
        }
        return stats;
    }

    public void recordTriggered(UUID uuid, String resonanceKey) {
        get(uuid).incrementTriggered(resonanceKey);
    }

    public void recordReceived(UUID uuid) {
        get(uuid).incrementReceived();
    }

    public void recordCombo(UUID uuid, int combo) {
        get(uuid).recordCombo(combo);
    }

    public void recordKillWithResonance(UUID uuid) {
        get(uuid).incrementKills();
    }

    public void recordDeathByResonance(UUID uuid) {
        get(uuid).incrementDeaths();
    }

    public void recordChainTriggered(UUID uuid) {
        get(uuid).incrementChains();
    }
}
