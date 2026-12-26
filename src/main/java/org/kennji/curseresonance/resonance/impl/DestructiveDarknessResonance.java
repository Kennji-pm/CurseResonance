package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class DestructiveDarknessResonance extends AbstractResonance {

    public DestructiveDarknessResonance(CurseResonance plugin) {
        super(plugin, "destructive-darkness");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(PotionEffectType.DARKNESS, VersionCompat.miningFatigue())
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType fatigue = VersionCompat.miningFatigue();
        return fatigue != null
                && player.hasPotionEffect(PotionEffectType.DARKNESS)
                && player.hasPotionEffect(fatigue);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double damage = scaledDamage(player, "damage-percent", 0.025, context);
        int duration = scaledDuration("duration-ticks", 80, context);
        int unluckAmp = getInt("unluck-amplifier", 1) + (context.comboLevel() - 1);

        dealDamage(player, damage);
        applyEffect(player, PotionEffectType.UNLUCK, duration, unluckAmp);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SCULK_SOUL;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.PARTICLE_SOUL_ESCAPE;
    }
}
