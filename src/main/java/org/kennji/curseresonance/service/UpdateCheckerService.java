package org.kennji.curseresonance.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.config.ConfigManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class UpdateCheckerService {

    private static final String LATEST_RELEASE_PAGE = "https://github.com/Kennji-pm/CurseResonance/releases/latest";
    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/Kennji-pm/CurseResonance/releases/latest";
    private static final String TAG_MARKER = "/releases/tag/";

    private final CurseResonance plugin;
    private final Set<UUID> notifiedPlayers = ConcurrentHashMap.newKeySet();

    private volatile Status status = Status.UNKNOWN;
    private volatile String latestVersion = "";
    private volatile String releaseUrl = LATEST_RELEASE_PAGE;

    public UpdateCheckerService(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void checkOnceOnStartup() {
        if (!plugin.getConfigManager().isUpdateCheckerEnabled()) {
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
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();

            ReleaseInfo info = fetchFromRedirect(client, currentVersion);
            if (info == null) {
                info = fetchFromApi(client, currentVersion);
            }
            if (info == null) {
                return;
            }

            String normalizedLatest = normalizeVersion(info.tag);
            String normalizedCurrent = normalizeVersion(currentVersion);
            if (normalizedLatest.isEmpty()) {
                status = Status.FAILED;
                return;
            }

            latestVersion = normalizedLatest;
            releaseUrl = info.url;
            status = isNewerVersion(normalizedLatest, normalizedCurrent) ? Status.OUTDATED : Status.UP_TO_DATE;

            Bukkit.getScheduler().runTask(plugin, this::notifyConsoleAndOnlineAdmins);
        } catch (Exception ex) {
            status = Status.FAILED;
            if (plugin.getConfigManager().isUpdateNotifyConsole()) {
                plugin.getLogger().warning("Update check failed: " + ex.getMessage());
            }
        }
    }

    private ReleaseInfo fetchFromRedirect(HttpClient client, String currentVersion) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(LATEST_RELEASE_PAGE))
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", "CurseResonance/" + currentVersion)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                Optional<String> locationOpt = response.headers().firstValue("Location");
                if (locationOpt.isPresent()) {
                    String location = locationOpt.get();
                    int markerIndex = location.indexOf(TAG_MARKER);
                    if (markerIndex >= 0) {
                        String tag = location.substring(markerIndex + TAG_MARKER.length());
                        int queryIndex = tag.indexOf('?');
                        if (queryIndex >= 0) {
                            tag = tag.substring(0, queryIndex);
                        }
                        int hashIndex = tag.indexOf('#');
                        if (hashIndex >= 0) {
                            tag = tag.substring(0, hashIndex);
                        }
                        return new ReleaseInfo(tag, location);
                    }
                    if (location.endsWith("/releases")) {
                        status = Status.UP_TO_DATE;
                        latestVersion = normalizeVersion(currentVersion);
                        releaseUrl = LATEST_RELEASE_PAGE;
                        Bukkit.getScheduler().runTask(plugin, this::notifyConsoleAndOnlineAdmins);
                        return null;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private ReleaseInfo fetchFromApi(HttpClient client, String currentVersion) {
        if (status == Status.UP_TO_DATE) {
            return null;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(LATEST_RELEASE_API))
                    .timeout(Duration.ofSeconds(5))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "CurseResonance/" + currentVersion)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            int code = response.statusCode();
            if (code == 404) {
                status = Status.UP_TO_DATE;
                latestVersion = normalizeVersion(currentVersion);
                releaseUrl = LATEST_RELEASE_PAGE;
                Bukkit.getScheduler().runTask(plugin, this::notifyConsoleAndOnlineAdmins);
                return null;
            }
            if (code == 403 || code == 429) {
                status = Status.FAILED;
                if (plugin.getConfigManager().isUpdateNotifyConsole()) {
                    plugin.getLogger().warning("Update check skipped due to GitHub rate limit (HTTP " + code + ").");
                }
                return null;
            }
            if (code != 200) {
                status = Status.FAILED;
                if (plugin.getConfigManager().isUpdateNotifyConsole()) {
                    plugin.getLogger().warning("Could not check for updates (HTTP " + code + ").");
                }
                return null;
            }

            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            String tag = json.has("tag_name") ? json.get("tag_name").getAsString() : "";
            String htmlUrl = json.has("html_url") ? json.get("html_url").getAsString() : LATEST_RELEASE_PAGE;
            return new ReleaseInfo(tag, htmlUrl);
        } catch (Exception ex) {
            status = Status.FAILED;
            if (plugin.getConfigManager().isUpdateNotifyConsole()) {
                plugin.getLogger().warning("Update check failed: " + ex.getMessage());
            }
            return null;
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

    private void sendStatusMessage(CommandSender target) {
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

    private record ReleaseInfo(String tag, String url) {
    }

    private enum Status {
        UNKNOWN,
        UP_TO_DATE,
        OUTDATED,
        FAILED
    }
}
