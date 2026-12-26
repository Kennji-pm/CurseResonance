package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Set;

public final class CursedFlameResonance extends AbstractResonance {

    public CursedFlameResonance(CurseResonance plugin) {
        super(plugin, "cursed-flame");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Set.of(PotionEffectType.WEAKNESS);
    }

    @Override
    public boolean canActivate(Player player) {
        return player.hasPotionEffect(PotionEffectType.WEAKNESS)
                && !player.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        int fireDuration = scaledDuration("fire-duration-ticks", 100, context);
        double damage = scaledDamage(player, "damage-percent", 0.015, context);

        player.setFireTicks(Math.max(player.getFireTicks(), fireDuration));
        dealDamage(player, damage);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SOUL_FIRE_FLAME;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_BLAZE_AMBIENT;
    }
}
