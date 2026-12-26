package org.kennji.curseresonance.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.config.MessageManager;
import org.kennji.curseresonance.model.PlayerStats;
import org.kennji.curseresonance.resonance.Resonance;
import org.kennji.curseresonance.service.CounterItemService;

import java.util.*;

public final class CurseResonanceCommand implements CommandExecutor, TabCompleter {

    private final CurseResonance plugin;

    public CurseResonanceCommand(CurseResonance plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        MessageManager messages = plugin.getMessageManager();
        if (args.length == 0) {
            sendHelp(sender, messages);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> sendHelp(sender, messages);
            case "info" -> {
                if (!checkPerm(sender, "curseresonance.info", messages)) {
                    return true;
                }
                sendInfo(sender, messages);
            }
            case "gui" -> {
                if (!checkPerm(sender, "curseresonance.gui", messages)) {
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    messages.send(sender, "command.player-only");
                    return true;
                }
                plugin.getResonanceGui().open(player);
            }
            case "stats" -> handleStats(sender, args, messages);
            case "test" -> handleTest(sender, args, messages);
            case "give" -> handleGive(sender, args, messages);
            case "reload" -> {
                if (!checkPerm(sender, "curseresonance.reload", messages)) {
                    return true;
                }
                plugin.reloadAll();
                messages.send(sender, "plugin.reloaded");
            }
            default -> messages.send(sender, "command.invalid-subcommand");
        }
        return true;
    }

    private void sendHelp(CommandSender sender, MessageManager messages) {
        messages.send(sender, "command.help.header");
        for (var line : messages.components("command.help.lines", Map.of())) {
            sender.sendMessage(line);
        }
    }

    private void sendInfo(CommandSender sender, MessageManager messages) {
        Collection<Resonance> all = plugin.getResonanceRegistry().getAll();
        messages.send(sender, "command.info.header", Map.of("count", String.valueOf(all.size())));
        for (Resonance resonance : all) {
            String key = resonance.getKey();
            messages.send(sender, "command.info.entry", Map.of(
                    "name", messages.getResonanceName(key),
                    "trigger", messages.getResonanceTrigger(key)
            ));
        }
        messages.send(sender, "command.info.footer");
    }

    private void handleStats(CommandSender sender, String[] args, MessageManager messages) {
        if (!checkPerm(sender, "curseresonance.stats", messages)) {
            return;
        }
        OfflinePlayer target;
        if (args.length >= 2) {
            if (!checkPerm(sender, "curseresonance.stats.others", messages)) {
                return;
            }
            target = resolveOfflinePlayer(args[1]);
            if (target == null) {
                messages.send(sender, "command.player-not-found", Map.of("player", args[1]));
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            messages.send(sender, "command.player-only");
            return;
        }

        PlayerStats stats = plugin.getStatsService().get(target.getUniqueId());
        String mostKey = stats.getMostTriggeredKey();
        String mostLabel = "none".equals(mostKey) ? messages.getRaw("stats.none", Map.of()) : messages.getResonanceName(mostKey);
        String targetName = target.getName() != null ? target.getName() : target.getUniqueId().toString();

        Map<String, String> placeholders = Map.of(
                "player", targetName,
                "received", String.valueOf(stats.getTotalReceived()),
                "triggered", String.valueOf(stats.getTotalTriggered()),
                "max_combo", String.valueOf(stats.getMaxCombo()),
                "chains", String.valueOf(stats.getChainsTriggered()),
                "most_frequent", mostLabel,
                "kills", String.valueOf(stats.getKillsWithResonance()),
                "deaths", String.valueOf(stats.getDeathsByResonance())
        );

        messages.send(sender, "stats.header", placeholders);
        for (var line : messages.components("stats.lines", placeholders)) {
            sender.sendMessage(line);
        }

        if (target.isOnline() && target.getPlayer() != null) {
            UUID uuid = target.getUniqueId();
            long immunityMs = plugin.getResonanceEngine().getImmunityRemainingMs(uuid);
            long antiMs = plugin.getResonanceEngine().getAntiPotionRemainingMs(uuid);
            if (immunityMs > 0L) {
                messages.send(sender, "stats.immunity", Map.of("seconds", String.format("%.1f", immunityMs / 1000.0)));
            }
            if (antiMs > 0L) {
                messages.send(sender, "stats.anti-potion", Map.of("seconds", String.format("%.1f", antiMs / 1000.0)));
            }
        }
    }

    private void handleTest(CommandSender sender, String[] args, MessageManager messages) {
        if (!checkPerm(sender, "curseresonance.test", messages)) {
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.test.usage");
            return;
        }
        Player target = resolveTargetPlayer(sender, args, 2, "command.test.console-usage", messages);
        if (target == null) {
            return;
        }

        String key = args[1].toLowerCase(Locale.ROOT);
        if ("clear".equals(key)) {
            plugin.getResonanceEngine().clearPlayerEffectsAndState(target);
            messages.send(sender, "command.test.cleared", Map.of("player", target.getName()));
            return;
        }

        if (!plugin.getConfigManager().isWorldAllowed(target.getWorld().getName())) {
            messages.send(sender, "command.world-not-allowed");
            return;
        }
        if (!plugin.getWorldGuardHook().isResonanceAllowed(target)) {
            messages.send(sender, "command.region-not-allowed");
            return;
        }

        if (!applyTestEffects(target, key)) {
            messages.send(sender, "command.test.invalid", Map.of("key", args[1]));
            messages.send(sender, "command.test.available", Map.of("keys", String.join(", ", plugin.getResonanceRegistry().getKeys())));
            return;
        }

        messages.send(sender, "command.test.activated", Map.of(
                "resonance", messages.getResonanceName(key),
                "player", target.getName()
        ));
    }

    private boolean applyTestEffects(Player player, String key) {
        int ticks = 200;
        switch (key) {
            case "total-decay" -> {
                add(player, PotionEffectType.POISON, ticks, 0);
                add(player, PotionEffectType.WITHER, ticks, 0);
            }
            case "endless-haunting" -> {
                add(player, PotionEffectType.BLINDNESS, ticks, 0);
                add(player, VersionCompat.slowness(), ticks, 0);
                add(player, PotionEffectType.WEAKNESS, ticks, 0);
            }
            case "destructive-darkness" -> {
                add(player, PotionEffectType.DARKNESS, ticks, 0);
                add(player, VersionCompat.miningFatigue(), ticks, 0);
            }
            case "frozen-soul" -> {
                add(player, VersionCompat.slowness(), ticks, 0);
                add(player, VersionCompat.miningFatigue(), ticks, 0);
            }
            case "toxic-corruption" -> {
                add(player, PotionEffectType.POISON, ticks, 0);
                add(player, PotionEffectType.HUNGER, ticks, 0);
            }
            case "void-erosion" -> {
                add(player, PotionEffectType.LEVITATION, ticks, 0);
                add(player, PotionEffectType.WITHER, ticks, 0);
            }
            case "cursed-flame" -> {
                player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
                add(player, PotionEffectType.WEAKNESS, ticks, 0);
            }
            case "nightmare-prison" -> {
                add(player, PotionEffectType.BLINDNESS, ticks, 0);
                add(player, VersionCompat.nausea(), ticks, 0);
                add(player, PotionEffectType.DARKNESS, ticks, 0);
            }
            case "blood-curse" -> {
                add(player, PotionEffectType.WITHER, ticks, 0);
                add(player, PotionEffectType.WEAKNESS, ticks, 0);
                add(player, PotionEffectType.HUNGER, ticks, 0);
            }
            case "frozen-abyss" -> {
                add(player, VersionCompat.slowness(), ticks, 0);
                add(player, PotionEffectType.DARKNESS, ticks, 0);
            }
            case "soul-drain" -> {
                add(player, PotionEffectType.WITHER, ticks, 0);
                add(player, PotionEffectType.BLINDNESS, ticks, 0);
            }
            case "venomous-lethargy" -> {
                add(player, PotionEffectType.POISON, ticks, 0);
                add(player, VersionCompat.slowness(), ticks, 0);
            }
            case "shattered-mind" -> {
                add(player, PotionEffectType.WEAKNESS, ticks, 0);
                add(player, VersionCompat.nausea(), ticks, 0);
            }
            case "despair", "cursed-armor" -> {
                plugin.getResonanceEngine().evaluate(player, true);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void add(Player player, PotionEffectType type, int ticks, int amp) {
        if (type != null) {
            player.addPotionEffect(new PotionEffect(type, ticks, amp, false, true, true));
        }
    }

    private void handleGive(CommandSender sender, String[] args, MessageManager messages) {
        if (!checkPerm(sender, "curseresonance.give", messages)) {
            return;
        }
        if (args.length < 2) {
            messages.send(sender, "command.give.usage");
            return;
        }
        String type = normalizeCounterItem(args[1]);
        if (type == null) {
            messages.send(sender, "command.give.invalid", Map.of("item", args[1]));
            return;
        }
        Player target = resolveTargetPlayer(sender, args, 2, "command.give.console-usage", messages);
        if (target == null) {
            return;
        }
        ItemStack item = plugin.getCounterItemService().createItem(type);
        if (item == null) {
            messages.send(sender, "command.give.invalid", Map.of("item", args[1]));
            return;
        }
        Map<Integer, ItemStack> overflow = target.getInventory().addItem(item);
        for (ItemStack extra : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), extra);
        }
        messages.send(sender, "command.give.success", Map.of(
                "item", messages.get("counter." + type + ".name"),
                "player", target.getName()
        ));
    }

    private String normalizeCounterItem(String input) {
        return switch (input.toLowerCase(Locale.ROOT)) {
            case "soulshield", "soul-shield", "shield" -> CounterItemService.TYPE_SOUL_SHIELD;
            case "purification", "purification-totem", "totem" -> CounterItemService.TYPE_PURIFICATION_TOTEM;
            case "antipotion", "anti-potion", "potion" -> CounterItemService.TYPE_ANTI_POTION;
            case "soultotem", "soul-totem" -> CounterItemService.TYPE_SOUL_TOTEM;
            default -> null;
        };
    }

    private Player resolveTargetPlayer(CommandSender sender, String[] args, int index, String consoleUsageKey, MessageManager messages) {
        if (args.length > index) {
            Player player = Bukkit.getPlayerExact(args[index]);
            if (player == null) {
                messages.send(sender, "command.player-not-found", Map.of("player", args[index]));
            }
            return player;
        }
        if (sender instanceof Player player) {
            return player;
        }
        messages.send(sender, consoleUsageKey);
        return null;
    }

    private OfflinePlayer resolveOfflinePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached != null && cached.hasPlayedBefore() ? cached : null;
    }

    private boolean checkPerm(CommandSender sender, String permission, MessageManager messages) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        messages.send(sender, "command.no-permission");
        return false;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("help", "info", "gui", "stats", "test", "give", "reload"));
        } else if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "test" -> {
                    options.addAll(plugin.getResonanceRegistry().getKeys());
                    options.add("clear");
                }
                case "give" -> options.addAll(List.of("soulshield", "purification", "antipotion", "soultotem"));
                case "stats" -> Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
                default -> {
                }
            }
        } else if (args.length == 3) {
            if ("test".equalsIgnoreCase(args[0]) || "give".equalsIgnoreCase(args[0])) {
                Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
            }
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(entry -> !entry.toLowerCase(Locale.ROOT).startsWith(prefix));
        return options;
    }
}
