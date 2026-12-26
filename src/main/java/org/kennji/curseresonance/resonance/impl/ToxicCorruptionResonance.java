package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Set;

public final class ToxicCorruptionResonance extends AbstractResonance {

    public ToxicCorruptionResonance(CurseResonance plugin) {
        super(plugin, "toxic-corruption");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Set.of(PotionEffectType.POISON, PotionEffectType.HUNGER);
    }

    @Override
    public boolean canActivate(Player player) {
        return player.hasPotionEffect(PotionEffectType.POISON)
                && player.hasPotionEffect(PotionEffectType.HUNGER);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double damage = scaledDamage(player, "damage-percent", 0.02, context);
        int duration = scaledDuration("duration-ticks", 80, context);
        int hungerAmp = getInt("hunger-amplifier", 1) + (context.comboLevel() - 1);

        dealDamage(player, damage);
        applyEffect(player, PotionEffectType.HUNGER, duration, hungerAmp);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.ITEM_SLIME;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_SPIDER_AMBIENT;
    }
}
