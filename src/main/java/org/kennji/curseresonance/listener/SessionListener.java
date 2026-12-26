package org.kennji.curseresonance.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.kennji.curseresonance.CurseResonance;

import java.util.UUID;

public final class SessionListener implements Listener {

    private final CurseResonance plugin;
    private final EffectListener effectListener;

    public SessionListener(CurseResonance plugin, EffectListener effectListener) {
        this.plugin = plugin;
        this.effectListener = effectListener;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        effectListener.removePlayer(uuid);
        plugin.getResonanceEngine().removePlayer(uuid);
        plugin.getPvPService().removePlayer(uuid);
        plugin.getDisplayService().removePlayer(uuid);
        plugin.getCounterItemService().removePlayer(uuid);
        plugin.getUpdateCheckerService().removePlayer(uuid);
    }
}
