package org.kennji.curseresonance.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.kennji.curseresonance.ui.ResonanceGui;

public final class GuiListener implements Listener {

    private final ResonanceGui gui;

    public GuiListener(ResonanceGui gui) {
        this.gui = gui;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ResonanceGui.Holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getRawSlot() >= 0 && event.getRawSlot() < event.getInventory().getSize()) {
            gui.handleClick(player, event.getRawSlot());
        }
    }
}
