package org.kennji.curseresonance.engine;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.model.ChainDefinition;
import org.kennji.curseresonance.model.ChainResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChainEngine {

    private final CurseResonance plugin;
    private final List<ChainDefinition> definitions = new ArrayList<>();
    private final Map<UUID, List<TriggeredEntry>> histories = new ConcurrentHashMap<>();

    public ChainEngine(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void load() {
        definitions.clear();
        ConfigurationSection section = plugin.getConfigManager().getChainDefinitionsSection();
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            List<String> sequence = entry.getStringList("sequence");
            if (sequence.size() < 2) {
                continue;
            }
            definitions.add(new ChainDefinition(
                    key,
                    List.copyOf(sequence),
                    Math.max(1.0, entry.getDouble("damage-multiplier", 1.25)),
                    Math.max(1.0, entry.getDouble("duration-multiplier", 1.2)),
                    entry.getString("effect", "NONE"),
                    entry.getString("bossbar-color", "PURPLE")
            ));
        }
    }

    public ChainResult recordAndCheck(Player player, String resonanceKey) {
        if (!plugin.getConfigManager().isChainEnabled() || definitions.isEmpty()) {
            return null;
        }
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        long window = plugin.getConfigManager().getChainWindowMs();

        List<TriggeredEntry> recent = histories.computeIfAbsent(uuid, k -> new ArrayList<>());
        synchronized (recent) {
            recent.removeIf(entry -> now - entry.timestamp > window);
            recent.add(new TriggeredEntry(resonanceKey, now));

            for (ChainDefinition def : definitions) {
                if (matches(recent, def.sequence())) {
                    recent.clear();
                    plugin.getStatsService().recordChainTriggered(uuid);
                    triggerChainPresentation(player, def);
                    return new ChainResult(def.key(), def.damageMultiplier(), def.durationMultiplier(), def.bossBarColor());
                }
            }
        }
        return null;
    }

    private boolean matches(List<TriggeredEntry> recent, List<String> sequence) {
        if (recent.size() < sequence.size()) {
            return false;
        }
        int start = recent.size() - sequence.size();
        for (int i = 0; i < sequence.size(); i++) {
            if (!recent.get(start + i).key.equals(sequence.get(i))) {
                return false;
            }
        }
        return true;
    }

    private void triggerChainPresentation(Player player, ChainDefinition def) {
        String displayName = plugin.getMessageManager().getChainName(def.key());
        if (plugin.getConfigManager().isChatNotificationEnabled()) {
            plugin.getMessageManager().send(player, "chain.activated", Map.of("chain", displayName));
        }
        plugin.getDisplayService().showChainActivation(player, def.key(), def.bossBarColor());
        plugin.getEffectVisualService().playChainEffect(player, def.effect());
    }

    public void removePlayer(UUID uuid) {
        histories.remove(uuid);
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        long window = plugin.getConfigManager().getChainWindowMs();
        histories.forEach((uuid, list) -> {
            synchronized (list) {
                list.removeIf(entry -> now - entry.timestamp > window);
            }
        });
        histories.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    private record TriggeredEntry(String key, long timestamp) {
    }
}
