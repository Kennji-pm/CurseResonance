package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Set;

public final class VoidErosionResonance extends AbstractResonance {

    public VoidErosionResonance(CurseResonance plugin) {
        super(plugin, "void-erosion");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Set.of(PotionEffectType.LEVITATION, PotionEffectType.WITHER);
    }

    @Override
    public boolean canActivate(Player player) {
        return player.hasPotionEffect(PotionEffectType.LEVITATION)
                && player.hasPotionEffect(PotionEffectType.WITHER);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double damage = scaledDamage(player, "damage-percent", 0.03, context);
        dealDamage(player, damage);

        if (getBoolean("levitation-inverse", true)) {
            double pull = Math.max(0.1, getDouble("pull-velocity", 0.45));
            double scaledPull = Math.min(1.5, pull * (1.0 + (context.comboLevel() - 1) * 0.2));
            player.removePotionEffect(PotionEffectType.LEVITATION);
            player.setVelocity(player.getVelocity().setY(-scaledPull));
        }

        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.REVERSE_PORTAL;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_ENDERMAN_SCREAM;
    }
}
