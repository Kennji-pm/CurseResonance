package org.kennji.curseresonance.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.config.ConfigManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class UpdateCheckerService {

    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/Kennji-pm/CurseResonance/releases/latest";
    private static final String RELEASES_PAGE = "https://github.com/Kennji-pm/CurseResonance/releases/latest";

    private final CurseResonance plugin;
    private final Set<UUID> notifiedPlayers = ConcurrentHashMap.newKeySet();

    private volatile Status status = Status.UNKNOWN;
    private volatile String latestVersion = "";
    private volatile String releaseUrl = RELEASES_PAGE;

    public UpdateCheckerService(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void checkOnceOnStartup() {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isUpdateCheckerEnabled()) {
            return;
        }
        String current = plugin.getPluginMeta().getVersion();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> fetchLatest(current));
    }

    public void notifyOnJoin(Player player) {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isUpdateCheckerEnabled() || !cfg.isUpdateNotifyIngame()) {
            return;
        }
        if (!player.hasPermission("curseresonance.admin")) {
            return;
        }
        if (status == Status.UNKNOWN || !notifiedPlayers.add(player.getUniqueId())) {
            return;
        }
        sendStatusMessage(player);
    }

    public void removePlayer(UUID uuid) {
        notifiedPlayers.remove(uuid);
    }

    private void fetchLatest(String currentVersion) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(LATEST_RELEASE_API))
                    .timeout(Duration.ofSeconds(5))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "CurseResonance/" + currentVersion)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                status = Status.FAILED;
                if (plugin.getConfigManager().isUpdateNotifyConsole()) {
                    plugin.getLogger().warning("Could not check for updates (HTTP " + response.statusCode() + ").");
                }
                return;
            }

            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            String tag = json.has("tag_name") ? json.get("tag_name").getAsString() : "";
            String htmlUrl = json.has("html_url") ? json.get("html_url").getAsString() : RELEASES_PAGE;
            String normalizedLatest = normalizeVersion(tag);
            String normalizedCurrent = normalizeVersion(currentVersion);

            if (normalizedLatest.isEmpty()) {
                status = Status.FAILED;
                return;
            }

            latestVersion = normalizedLatest;
            releaseUrl = htmlUrl;
            status = isNewerVersion(normalizedLatest, normalizedCurrent) ? Status.OUTDATED : Status.UP_TO_DATE;

            Bukkit.getScheduler().runTask(plugin, this::notifyConsoleAndOnlineAdmins);
        } catch (Exception ex) {
            status = Status.FAILED;
            if (plugin.getConfigManager().isUpdateNotifyConsole()) {
                plugin.getLogger().warning("Update check failed: " + ex.getMessage());
            }
        }
    }

    private void notifyConsoleAndOnlineAdmins() {
        ConfigManager cfg = plugin.getConfigManager();
        if (cfg.isUpdateNotifyConsole()) {
            sendStatusMessage(Bukkit.getConsoleSender());
        }
        if (cfg.isUpdateNotifyIngame()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                notifyOnJoin(player);
            }
        }
    }

    private void sendStatusMessage(org.bukkit.command.CommandSender target) {
        String current = plugin.getPluginMeta().getVersion();
        if (status == Status.OUTDATED) {
            plugin.getMessageManager().send(target, "update.available", Map.of(
                    "current", current,
                    "latest", latestVersion,
                    "url", releaseUrl
            ));
        } else if (status == Status.UP_TO_DATE) {
            plugin.getMessageManager().send(target, "update.up-to-date", Map.of(
                    "current", current
            ));
        }
    }

    private String normalizeVersion(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed;
    }

    private boolean isNewerVersion(String latest, String current) {
        String[] latestParts = latest.split("[^0-9]+");
        String[] currentParts = current.split("[^0-9]+");
        int max = Math.max(latestParts.length, currentParts.length);
        for (int i = 0; i < max; i++) {
            int l = parsePart(latestParts, i);
            int c = parsePart(currentParts, i);
            if (l != c) {
                return l > c;
            }
        }
        return false;
    }

    private int parsePart(String[] parts, int index) {
        if (index >= parts.length || parts[index].isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(parts[index]);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private enum Status {
        UNKNOWN,
        UP_TO_DATE,
        OUTDATED,
        FAILED
    }
}
