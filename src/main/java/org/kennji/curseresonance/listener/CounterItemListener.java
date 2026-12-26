package org.kennji.curseresonance.listener;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.service.CounterItemService;
import org.kennji.curseresonance.util.EffectUtil;

import java.util.Map;

public final class CounterItemListener implements Listener {

    private final CurseResonance plugin;

    public CounterItemListener(CurseResonance plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        String type = plugin.getCounterItemService().getCounterType(item);
        if (type == null || CounterItemService.TYPE_SOUL_SHIELD.equals(type)) {
            return;
        }

        event.setCancelled(true);
        if (!plugin.getCounterItemService().isEnabled(type)) {
            plugin.getMessageManager().send(player, "counter.disabled");
            return;
        }

        switch (type) {
            case CounterItemService.TYPE_ANTI_POTION -> useAntiPotion(player, item);
            case CounterItemService.TYPE_PURIFICATION_TOTEM -> useCleanseTotem(player, item, "counter.purification-totem.used");
            case CounterItemService.TYPE_SOUL_TOTEM -> useCleanseTotem(player, item, "counter.soul-totem.used");
            default -> {
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off = player.getInventory().getItemInOffHand();
        boolean isSoulTotem = CounterItemService.TYPE_SOUL_TOTEM.equals(plugin.getCounterItemService().getCounterType(main))
                || CounterItemService.TYPE_SOUL_TOTEM.equals(plugin.getCounterItemService().getCounterType(off));

        if (!isSoulTotem || !plugin.getCounterItemService().isEnabled(CounterItemService.TYPE_SOUL_TOTEM)) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (plugin.getCounterItemService().shouldSoulTotemClearEffects()) {
                EffectUtil.clearNegativeEffects(player);
                plugin.getResonanceEngine().deactivateAll(player);
            }
            double maxHealth = VersionCompat.getMaxHealth(player);
            double healTarget = maxHealth * plugin.getCounterItemService().getSoulTotemHealPercent();
            player.setHealth(Math.min(maxHealth, Math.max(player.getHealth(), healTarget)));
            plugin.getMessageManager().send(player, "counter.soul-totem.resurrected");
        }, 1L);
    }

    private void useAntiPotion(Player player, ItemStack item) {
        long durationMs = plugin.getCounterItemService().getAntiPotionDurationSeconds() * 1000L;
        plugin.getResonanceEngine().activateAntiPotion(player, durationMs);
        consumeMainHand(player, item);
    }

    private void useCleanseTotem(Player player, ItemStack item, String messagePath) {
        int removed = EffectUtil.clearNegativeEffects(player);
        if (removed <= 0) {
            plugin.getMessageManager().send(player, "counter.no-effects");
            return;
        }
        consumeMainHand(player, item);
        plugin.getResonanceEngine().deactivateAll(player);
        plugin.getMessageManager().send(player, messagePath, Map.of("count", String.valueOf(removed)));

        if (plugin.getConfigManager().isParticlesEnabled()) {
            Particle particle = VersionCompat.resolveParticle("END_ROD", Particle.HEART);
            player.getWorld().spawnParticle(particle, player.getLocation().add(0, 1.0, 0), 14, 0.35, 0.45, 0.35, 0.03);
        }
        if (plugin.getConfigManager().isSoundsEnabled()) {
            Sound sound = VersionCompat.resolveSound("ITEM_TOTEM_USE", Sound.ENTITY_PLAYER_LEVELUP);
            player.getWorld().playSound(player.getLocation(), sound, 0.5f * plugin.getConfigManager().getSoundVolumeMultiplier(), 1.15f);
        }
    }

    private void consumeMainHand(Player player, ItemStack item) {
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
    }
}
