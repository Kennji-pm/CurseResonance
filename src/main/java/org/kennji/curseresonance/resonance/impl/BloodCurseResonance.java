package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Set;

public final class BloodCurseResonance extends AbstractResonance {

    public BloodCurseResonance(CurseResonance plugin) {
        super(plugin, "blood-curse");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Set.of(PotionEffectType.WITHER, PotionEffectType.WEAKNESS, PotionEffectType.HUNGER);
    }

    @Override
    public boolean canActivate(Player player) {
        return player.hasPotionEffect(PotionEffectType.WITHER)
                && player.hasPotionEffect(PotionEffectType.WEAKNESS)
                && player.hasPotionEffect(PotionEffectType.HUNGER);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double damage = scaledDamage(player, "damage-percent", 0.04, context);
        int durationTicks = scaledDuration("duration-ticks", 100, context);
        double reduction = getDouble("healing-reduction", 0.55);

        dealDamage(player, damage);
        plugin.getResonanceEngine().setBloodCurse(player.getUniqueId(), reduction, durationTicks * 50L);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.DRIPPING_LAVA;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_ZOMBIE_VILLAGER_CURE;
    }
}
