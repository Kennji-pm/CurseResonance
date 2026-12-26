package org.kennji.curseresonance.ui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.config.GuiConfig;
import org.kennji.curseresonance.resonance.Resonance;
import org.kennji.curseresonance.util.ColorUtil;

import java.util.*;

public final class ResonanceGui {

    private static final int[] DEFAULT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            31
    };

    private final CurseResonance plugin;
    private final Map<Integer, String> slotToResonance = new HashMap<>();

    public ResonanceGui(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        GuiConfig gui = plugin.getGuiConfig();
        int size = gui.getSize();
        Holder holder = new Holder();
        Inventory inventory = Bukkit.createInventory(holder, size, gui.getTitle());
        holder.setInventory(inventory);

        ItemStack filler = createItem(gui.getFillerMaterial(), Component.text(" "), List.of());
        for (int i = 0; i < size; i++) {
            inventory.setItem(i, filler);
        }

        placeStaticItem(inventory, gui, "header", 4, Material.BOOK);
        placeStaticItem(inventory, gui, "counter-info", 49, Material.TOTEM_OF_UNDYING);
        placeStaticItem(inventory, gui, "close", 45, Material.BARRIER);

        slotToResonance.clear();
        List<Resonance> resonances = plugin.getResonanceRegistry().getAllAsList();
        boolean isAdmin = player.hasPermission("curseresonance.admin");

        for (int i = 0; i < resonances.size(); i++) {
            Resonance resonance = resonances.get(i);
            String key = resonance.getKey();
            int fallbackSlot = i < DEFAULT_SLOTS.length ? DEFAULT_SLOTS[i] : -1;
            int slot = gui.getResonanceSlot(key, fallbackSlot);
            if (slot < 0 || slot >= size) {
                continue;
            }
            Material material = gui.getResonanceMaterial(key, Material.PAPER);
            inventory.setItem(slot, buildResonanceItem(resonance, material, isAdmin));
            slotToResonance.put(slot, key);
        }

        player.openInventory(inventory);
    }

    public void handleClick(Player player, int slot) {
        GuiConfig gui = plugin.getGuiConfig();
        if (slot == gui.getSlot("close", 45)) {
            player.closeInventory();
            return;
        }
        String key = slotToResonance.get(slot);
        if (key == null || !player.hasPermission("curseresonance.admin")) {
            return;
        }
        boolean nextState = !plugin.getConfigManager().isResonanceEnabled(key);
        plugin.getConfigManager().setResonanceEnabled(key, nextState);
        if (!nextState) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                plugin.getResonanceEngine().evaluate(online, true);
            }
        }
        String stateText = plugin.getMessageManager().getRaw(nextState ? "gui.state-enabled" : "gui.state-disabled", Map.of());
        String name = plugin.getMessageManager().getResonanceName(key);
        plugin.getMessageManager().send(player, "gui.toggled", Map.of("state", stateText, "resonance", name));
        open(player);
    }

    private void placeStaticItem(Inventory inventory, GuiConfig gui, String path, int fallbackSlot, Material fallbackMat) {
        int slot = gui.getSlot(path, fallbackSlot);
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        inventory.setItem(slot, createItem(gui.getMaterial(path, fallbackMat), gui.getName(path, path), gui.getLore(path)));
    }

    private ItemStack buildResonanceItem(Resonance resonance, Material material, boolean isAdmin) {
        GuiConfig gui = plugin.getGuiConfig();
        String key = resonance.getKey();
        Component name = ColorUtil.itemComponent(plugin.getMessageManager().getResonanceName(key));
        String trigger = plugin.getMessageManager().getResonanceTrigger(key);
        String effect = plugin.getMessageManager().getResonanceEffect(key);
        double cooldownSec = plugin.getConfigManager().getResonanceCooldownMs(key) / 1000.0;
        String cooldownText = cooldownSec % 1.0 == 0.0 ? String.valueOf((long) cooldownSec) : String.format("%.1f", cooldownSec);
        int maxCombo = plugin.getConfigManager().getComboMaxStacks();
        int comboBonus = (int) Math.round(plugin.getConfigManager().getComboDamagePerStack() * 100.0);
        String status = gui.getStatusText(resonance.isEnabled());
        String adminHint = isAdmin ? gui.getAdminHint() : "";

        List<Component> lore = new ArrayList<>();
        for (String line : gui.getResonanceLoreTemplate()) {
            String resolved = line
                    .replace("{trigger}", trigger)
                    .replace("{effect}", effect)
                    .replace("{cooldown}", cooldownText)
                    .replace("{max_combo}", String.valueOf(maxCombo))
                    .replace("{combo_bonus}", String.valueOf(comboBonus))
                    .replace("{status}", status)
                    .replace("{admin_hint}", adminHint);
            if (resolved.isEmpty() && line.equals("{admin_hint}")) {
                continue;
            }
            lore.add(ColorUtil.itemComponent(resolved));
        }

        return createItem(material, name, lore);
    }

    private ItemStack createItem(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            if (lore != null && !lore.isEmpty()) {
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public static final class Holder implements InventoryHolder {
        private Inventory inventory;

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
