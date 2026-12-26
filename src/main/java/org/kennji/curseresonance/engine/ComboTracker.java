package org.kennji.curseresonance.engine;

import org.kennji.curseresonance.config.ConfigManager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ComboTracker {

    private final ConfigManager config;
    private final Map<UUID, Map<String, ComboEntry>> combos = new ConcurrentHashMap<>();

    public ComboTracker(ConfigManager config) {
        this.config = config;
    }

    public int increment(UUID uuid, String resonanceKey) {
        if (!config.isComboEnabled()) {
            return 1;
        }
        long now = System.currentTimeMillis();
        long resetMs = config.getComboResetMs();
        int maxStacks = config.getComboMaxStacks();

        Map<String, ComboEntry> playerCombos = combos.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>());
        ComboEntry updated = playerCombos.compute(resonanceKey, (k, existing) -> {
            if (existing == null || now - existing.timestamp > resetMs) {
                return new ComboEntry(1, now);
            }
            return new ComboEntry(Math.min(existing.level + 1, maxStacks), now);
        });
        return updated.level;
    }

    public int getCurrent(UUID uuid, String resonanceKey) {
        if (!config.isComboEnabled()) {
            return 1;
        }
        Map<String, ComboEntry> playerCombos = combos.get(uuid);
        if (playerCombos == null) {
            return 1;
        }
        ComboEntry entry = playerCombos.get(resonanceKey);
        if (entry == null || System.currentTimeMillis() - entry.timestamp > config.getComboResetMs()) {
            return 1;
        }
        return entry.level;
    }

    public void removePlayer(UUID uuid) {
        combos.remove(uuid);
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        long resetMs = config.getComboResetMs();
        combos.values().forEach(map -> map.entrySet().removeIf(e -> now - e.getValue().timestamp > resetMs));
        combos.entrySet().removeIf(e -> e.getValue().isEmpty());
    }

    private record ComboEntry(int level, long timestamp) {
    }
}
