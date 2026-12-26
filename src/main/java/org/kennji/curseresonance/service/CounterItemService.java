package org.kennji.curseresonance.service;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.util.ColorUtil;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CounterItemService {

    public static final String TYPE_SOUL_SHIELD = "soul-shield";
    public static final String TYPE_PURIFICATION_TOTEM = "purification-totem";
    public static final String TYPE_ANTI_POTION = "anti-potion";
    public static final String TYPE_SOUL_TOTEM = "soul-totem";

    private final CurseResonance plugin;
    private final NamespacedKey itemTypeKey;
    private final Map<UUID, Long> soulShieldCooldowns = new ConcurrentHashMap<>();

    public CounterItemService(CurseResonance plugin) {
        this.plugin = plugin;
        this.itemTypeKey = new NamespacedKey(plugin, "counter_item_type");
    }

    public String getCounterType(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        String pdcValue = meta.getPersistentDataContainer().get(itemTypeKey, PersistentDataType.STRING);
        if (pdcValue != null) {
            return pdcValue;
        }
        if (meta.hasCustomModelData()) {
            int cmd = meta.getCustomModelData();
            if (cmd == getCustomModelData(TYPE_SOUL_SHIELD, 1001)) {
                return TYPE_SOUL_SHIELD;
            }
            if (cmd == getCustomModelData(TYPE_PURIFICATION_TOTEM, 1002)) {
                return TYPE_PURIFICATION_TOTEM;
            }
            if (cmd == getCustomModelData(TYPE_ANTI_POTION, 1003)) {
                return TYPE_ANTI_POTION;
            }
            if (cmd == getCustomModelData(TYPE_SOUL_TOTEM, 1004)) {
                return TYPE_SOUL_TOTEM;
            }
        }
        return null;
    }

    public boolean isEnabled(String type) {
        return plugin.getConfigManager().raw().getBoolean("counter-items." + type + ".enabled", true);
    }

    public ItemStack createItem(String type) {
        return switch (type) {
            case TYPE_SOUL_SHIELD -> buildBaseItem(TYPE_SOUL_SHIELD, Material.TOTEM_OF_UNDYING, 1001, Map.of());
            case TYPE_PURIFICATION_TOTEM -> buildBaseItem(TYPE_PURIFICATION_TOTEM, Material.ECHO_SHARD, 1002, Map.of());
            case TYPE_SOUL_TOTEM -> buildBaseItem(TYPE_SOUL_TOTEM, Material.TOTEM_OF_UNDYING, 1004, Map.of());
            case TYPE_ANTI_POTION -> buildAntiPotion();
            default -> null;
        };
    }

    public boolean tryBlockWithSoulShield(Player player) {
        if (!isEnabled(TYPE_SOUL_SHIELD)) {
            return false;
        }
        UUID uuid = player.getUniqueId();
        long cooldownMs = plugin.getConfigManager().raw().getLong("counter-items.soul-shield.cooldown-ms", 10000L);
        Long last = soulShieldCooldowns.get(uuid);
        if (last != null && System.currentTimeMillis() - last < cooldownMs) {
            return false;
        }
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (TYPE_SOUL_SHIELD.equals(getCounterType(item))) {
                consume(item);
                if (item.getAmount() <= 0) {
                    player.getInventory().setItem(i, null);
                }
                soulShieldCooldowns.put(uuid, System.currentTimeMillis());
                plugin.getMessageManager().send(player, "counter.soul-shield.used");
                return true;
            }
        }
        return false;
    }

    public int getAntiPotionDurationSeconds() {
        return Math.max(1, plugin.getConfigManager().raw().getInt("counter-items.anti-potion.duration-seconds", 30));
    }

    public double getSoulTotemHealPercent() {
        return Math.max(0.05, Math.min(1.0,
                plugin.getConfigManager().raw().getDouble("counter-items.soul-totem.resurrection-heal-percent", 0.5)));
    }

    public boolean shouldSoulTotemClearEffects() {
        return plugin.getConfigManager().raw().getBoolean("counter-items.soul-totem.clear-effects-on-resurrect", true);
    }

    public void removePlayer(UUID uuid) {
        soulShieldCooldowns.remove(uuid);
    }

    private ItemStack buildBaseItem(String type, Material defaultMaterial, int defaultCmd, Map<String, String> placeholders) {
        String matName = plugin.getConfigManager().raw().getString("counter-items." + type + ".material");
        Material material = matName != null ? Material.matchMaterial(matName) : null;
        if (material == null) {
            material = defaultMaterial;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ColorUtil.itemComponent(plugin.getMessageManager().getRaw("counter." + type + ".name", placeholders)));
            List<Component> lore = ColorUtil.itemComponents(
                    plugin.getMessageManager().getRawList("counter." + type + ".lore", placeholders)
            );
            if (!lore.isEmpty()) {
                meta.lore(lore);
            }
            meta.setCustomModelData(getCustomModelData(type, defaultCmd));
            meta.getPersistentDataContainer().set(itemTypeKey, PersistentDataType.STRING, type);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildAntiPotion() {
        int duration = getAntiPotionDurationSeconds();
        ItemStack item = buildBaseItem(TYPE_ANTI_POTION, Material.POTION, 1003,
                Map.of("duration", String.valueOf(duration)));
        if (item.getItemMeta() instanceof PotionMeta potionMeta) {
            potionMeta.setColor(parseRgb(plugin.getConfigManager().raw().getString("counter-items.anti-potion.color-rgb", "128,48,180")));
            item.setItemMeta(potionMeta);
        }
        return item;
    }

    private int getCustomModelData(String type, int fallback) {
        return plugin.getConfigManager().raw().getInt("counter-items." + type + ".custom-model-data", fallback);
    }

    private Color parseRgb(String raw) {
        if (raw == null) {
            return Color.fromRGB(128, 48, 180);
        }
        String[] parts = raw.split(",");
        if (parts.length != 3) {
            return Color.fromRGB(128, 48, 180);
        }
        try {
            int r = Math.max(0, Math.min(255, Integer.parseInt(parts[0].trim())));
            int g = Math.max(0, Math.min(255, Integer.parseInt(parts[1].trim())));
            int b = Math.max(0, Math.min(255, Integer.parseInt(parts[2].trim())));
            return Color.fromRGB(r, g, b);
        } catch (NumberFormatException ex) {
            return Color.fromRGB(128, 48, 180);
        }
    }

    private void consume(ItemStack item) {
        item.setAmount(item.getAmount() - 1);
    }
}
