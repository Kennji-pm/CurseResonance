package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

public final class DespairResonance extends AbstractResonance {

    public DespairResonance(CurseResonance plugin) {
        super(plugin, "despair");
    }

    @Override
    public boolean isEquipmentBased() {
        return true;
    }

    @Override
    public boolean canActivate(Player player) {
        Enchantment vanishing = VersionCompat.vanishingCurse();
        Enchantment binding = VersionCompat.bindingCurse();
        if (vanishing == null || binding == null) {
            return false;
        }
        boolean hasVanishingArmor = false;
        boolean hasBindingArmor = false;
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor == null || armor.getType() == Material.AIR) {
                continue;
            }
            if (armor.containsEnchantment(vanishing)) {
                hasVanishingArmor = true;
            }
            if (armor.containsEnchantment(binding)) {
                hasBindingArmor = true;
            }
        }
        if (getBoolean("require-binding-on-hand", false)) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            boolean hasBindingHand = hand.getType() != Material.AIR && hand.containsEnchantment(binding);
            return hasVanishingArmor && hasBindingHand;
        }
        return hasVanishingArmor && hasBindingArmor;
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        int duration = scaledDuration("duration-ticks", 80, context);
        int fatigueAmp = getInt("mining-fatigue-amplifier", 1);
        int weaknessAmp = getInt("weakness-amplifier", 1);

        applyEffect(player, VersionCompat.miningFatigue(), duration, fatigueAmp);
        applyEffect(player, PotionEffectType.WEAKNESS, duration, weaknessAmp);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.ASH;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_ELDER_GUARDIAN_CURSE;
    }
}
