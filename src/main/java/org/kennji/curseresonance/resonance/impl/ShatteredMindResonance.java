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

public final class ShatteredMindResonance extends AbstractResonance {

    public ShatteredMindResonance(CurseResonance plugin) {
        super(plugin, "shattered-mind");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(PotionEffectType.WEAKNESS, VersionCompat.nausea())
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType nausea = VersionCompat.nausea();
        return nausea != null
                && player.hasPotionEffect(PotionEffectType.WEAKNESS)
                && player.hasPotionEffect(nausea);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        int duration = scaledDuration("duration-ticks", 80, context);
        int blindnessAmp = getInt("blindness-amplifier", 0);
        int fatigueAmp = getInt("mining-fatigue-amplifier", 1) + (context.comboLevel() - 1);

        applyEffect(player, PotionEffectType.BLINDNESS, duration, blindnessAmp);
        applyEffect(player, VersionCompat.miningFatigue(), duration, fatigueAmp);
        if (getBoolean("apply-darkness", true)) {
            applyEffect(player, PotionEffectType.DARKNESS, Math.max(20, duration / 2), 0);
        }
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SMOKE;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_PHANTOM_HURT;
    }
}
