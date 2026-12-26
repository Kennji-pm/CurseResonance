package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

public final class CursedArmorResonance extends AbstractResonance {

    public CursedArmorResonance(CurseResonance plugin) {
        super(plugin, "cursed-armor");
    }

    @Override
    public boolean isEquipmentBased() {
        return true;
    }

    @Override
    public boolean canActivate(Player player) {
        Enchantment vanishing = VersionCompat.vanishingCurse();
        Enchantment binding = VersionCompat.bindingCurse();
        if (vanishing == null && binding == null) {
            return false;
        }
        int cursedPieces = 0;
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor == null || armor.getType() == Material.AIR) {
                continue;
            }
            boolean hasVanishing = vanishing != null && armor.containsEnchantment(vanishing);
            boolean hasBinding = binding != null && armor.containsEnchantment(binding);
            if (hasVanishing || hasBinding) {
                cursedPieces++;
            }
        }
        return cursedPieces >= 4;
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double thornsMult = getDouble("thorns-multiplier", 1.75) + (context.comboLevel() - 1) * 0.25;
        double damageTakenBonus = getDouble("damage-taken-bonus", 0.25);
        int durationTicks = scaledDuration("duration-ticks", 100, context);

        plugin.getResonanceEngine().setCursedArmorState(
                player.getUniqueId(),
                thornsMult,
                damageTakenBonus,
                durationTicks * 50L
        );
        playVisuals(player, context);
    }

    @Override
    public void onDeactivate(Player player) {
        plugin.getResonanceEngine().clearCursedArmorState(player.getUniqueId());
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.WITCH;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ITEM_ARMOR_EQUIP_NETHERITE;
    }
}
