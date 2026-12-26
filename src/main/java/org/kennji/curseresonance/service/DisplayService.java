package org.kennji.curseresonance.service;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.config.ConfigManager;
import org.kennji.curseresonance.util.ColorUtil;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class DisplayService {

    private final CurseResonance plugin;
    private final Map<UUID, BossBar> bossBars = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> bossBarTasks = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> activeLabels = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastBossBar = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastTitle = new ConcurrentHashMap<>();

    private BukkitTask actionBarTask;

    public DisplayService(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        if (!plugin.getConfigManager().isActionBarEnabled()) {
            return;
        }
        long interval = plugin.getConfigManager().getActionBarIntervalTicks();
        actionBarTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickActionBars, 0L, interval);
    }

    public void stop() {
        if (actionBarTask != null) {
            actionBarTask.cancel();
            actionBarTask = null;
        }
        bossBarTasks.values().forEach(BukkitTask::cancel);
        bossBarTasks.clear();
        bossBars.forEach((uuid, bar) -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.hideBossBar(bar);
            }
        });
        bossBars.clear();
        activeLabels.clear();
    }

    public void markActive(Player player, String resonanceKey) {
        UUID uuid = player.getUniqueId();
        Set<String> set = activeLabels.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet());
        set.add(resonanceKey);

        long duration = plugin.getConfigManager().getActionBarDurationTicks();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Set<String> current = activeLabels.get(uuid);
            if (current != null && !plugin.getResonanceEngine().isImmune(uuid)) {
                current.remove(resonanceKey);
            }
        }, duration);
    }

    public void markInactive(Player player, String resonanceKey) {
        Set<String> set = activeLabels.get(player.getUniqueId());
        if (set != null) {
            set.remove(resonanceKey);
        }
    }

    public void showActivation(Player player, String resonanceKey, String colorName) {
        ConfigManager cfg = plugin.getConfigManager();
        String resonanceName = plugin.getMessageManager().getResonanceName(resonanceKey);
        Component barText = plugin.getMessageManager().component("display.bossbar-resonance",
                Map.of("resonance", resonanceName));
        showBossBar(player, barText, colorName, false);

        if (cfg.isTitleEnabled() && cfg.isTitleForResonances()) {
            Component title = ColorUtil.component(resonanceName);
            Component subtitle = ColorUtil.component(plugin.getMessageManager().getResonanceEffect(resonanceKey));
            showTitle(player, title, subtitle);
        }
    }

    public void showChainActivation(Player player, String chainKey, String colorName) {
        ConfigManager cfg = plugin.getConfigManager();
        String chainName = plugin.getMessageManager().getChainName(chainKey);
        Component barText = plugin.getMessageManager().component("display.bossbar-chain",
                Map.of("chain", chainName));
        showBossBar(player, barText, colorName, true);

        if (cfg.isTitleEnabled() && cfg.isTitleForChains()) {
            Component title = plugin.getMessageManager().component("display.chain-title");
            Component subtitle = plugin.getMessageManager().component("display.chain-subtitle",
                    Map.of("chain", chainName));
            showTitle(player, title, subtitle);
        }
    }

    private void showBossBar(Player player, Component title, String colorName, boolean bypassCooldown) {
        ConfigManager cfg = plugin.getConfigManager();
        if (!cfg.isBossBarEnabled()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long last = lastBossBar.get(uuid);
        if (!bypassCooldown && last != null && now - last < cfg.getBossBarCooldownMs()) {
            return;
        }
        lastBossBar.put(uuid, now);

        BukkitTask existing = bossBarTasks.remove(uuid);
        if (existing != null) {
            existing.cancel();
        }

        BossBar.Color color = parseColor(cfg.isPerResonanceBossBarColor() ? colorName : cfg.getDefaultBossBarColor());
        BossBar.Overlay overlay = parseOverlay(cfg.getBossBarStyle());

        BossBar bar = bossBars.computeIfAbsent(uuid, k -> BossBar.bossBar(title, 1.0f, color, overlay));
        bar.name(title);
        bar.color(color);
        bar.overlay(overlay);
        bar.progress(1.0f);
        player.showBossBar(bar);

        int duration = cfg.getBossBarDurationTicks();
        int step = 2;
        int[] remaining = {duration};
        BukkitTask[] holder = new BukkitTask[1];
        holder[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || remaining[0] <= 0) {
                if (player.isOnline()) {
                    player.hideBossBar(bar);
                }
                bossBarTasks.remove(uuid, holder[0]);
                holder[0].cancel();
                return;
            }
            bar.progress(Math.max(0.0f, Math.min(1.0f, (float) remaining[0] / duration)));
            remaining[0] -= step;
        }, 0L, step);
        bossBarTasks.put(uuid, holder[0]);
    }

    private void showTitle(Player player, Component title, Component subtitle) {
        ConfigManager cfg = plugin.getConfigManager();
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long last = lastTitle.get(uuid);
        if (last != null && now - last < cfg.getTitleCooldownMs()) {
            return;
        }
        lastTitle.put(uuid, now);
        Title.Times times = Title.Times.times(
                Duration.ofMillis(cfg.getTitleFadeIn() * 50L),
                Duration.ofMillis(cfg.getTitleStay() * 50L),
                Duration.ofMillis(cfg.getTitleFadeOut() * 50L)
        );
        player.showTitle(Title.title(title, subtitle, times));
    }

    private void tickActionBars() {
        String separator = plugin.getMessageManager().getRaw("display.actionbar-separator", Map.of());
        for (Player player : Bukkit.getOnlinePlayers()) {
            Set<String> keys = activeLabels.get(player.getUniqueId());
            if (keys == null || keys.isEmpty()) {
                continue;
            }
            List<String> names = new ArrayList<>();
            for (String key : keys) {
                String name = plugin.getMessageManager().getResonanceName(key);
                if (!name.isEmpty()) {
                    names.add(name);
                }
            }
            if (names.isEmpty()) {
                continue;
            }
            Component text = plugin.getMessageManager().component("display.actionbar-format",
                    Map.of("resonances", String.join(separator, names)));
            player.sendActionBar(text);
        }
    }

    public void removePlayer(UUID uuid) {
        activeLabels.remove(uuid);
        lastBossBar.remove(uuid);
        lastTitle.remove(uuid);
        BukkitTask task = bossBarTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        BossBar bar = bossBars.remove(uuid);
        if (bar != null) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.hideBossBar(bar);
            }
        }
    }

    private BossBar.Color parseColor(String name) {
        if (name == null) {
            return BossBar.Color.RED;
        }
        try {
            return BossBar.Color.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return BossBar.Color.RED;
        }
    }

    private BossBar.Overlay parseOverlay(String name) {
        if (name == null) {
            return BossBar.Overlay.NOTCHED_10;
        }
        return switch (name.trim().toUpperCase(Locale.ROOT)) {
            case "SOLID", "PROGRESS" -> BossBar.Overlay.PROGRESS;
            case "SEGMENTED_6", "NOTCHED_6" -> BossBar.Overlay.NOTCHED_6;
            case "SEGMENTED_12", "NOTCHED_12" -> BossBar.Overlay.NOTCHED_12;
            case "SEGMENTED_20", "NOTCHED_20" -> BossBar.Overlay.NOTCHED_20;
            default -> BossBar.Overlay.NOTCHED_10;
        };
    }
}
