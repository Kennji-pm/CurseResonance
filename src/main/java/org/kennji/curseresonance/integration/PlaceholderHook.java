package org.kennji.curseresonance.integration;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.model.PlayerStats;

import java.util.Locale;

public final class PlaceholderHook extends PlaceholderExpansion {

    private final CurseResonance plugin;

    public PlaceholderHook(CurseResonance plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "curseresonance";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        if (offlinePlayer == null) {
            return "";
        }
        PlayerStats stats = plugin.getStatsService().get(offlinePlayer.getUniqueId());
        String key = params.toLowerCase(Locale.ROOT);

        return switch (key) {
            case "total_triggered" -> String.valueOf(stats.getTotalTriggered());
            case "total_received" -> String.valueOf(stats.getTotalReceived());
            case "most_triggered" -> stats.getMostTriggeredKey();
            case "current_combo" -> String.valueOf(stats.getCurrentCombo());
            case "max_combo" -> String.valueOf(stats.getMaxCombo());
            case "kills_with_resonance" -> String.valueOf(stats.getKillsWithResonance());
            case "deaths_by_resonance" -> String.valueOf(stats.getDeathsByResonance());
            case "chains_triggered" -> String.valueOf(stats.getChainsTriggered());
            default -> {
                if (key.startsWith("resonance_") && key.endsWith("_count")) {
                    String resonanceKey = key.substring("resonance_".length(), key.length() - "_count".length());
                    yield String.valueOf(stats.getResonanceCount(resonanceKey));
                }
                yield null;
            }
        };
    }
}
