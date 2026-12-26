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

public final class NightmarePrisonResonance extends AbstractResonance {

    public NightmarePrisonResonance(CurseResonance plugin) {
        super(plugin, "nightmare-prison");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(PotionEffectType.BLINDNESS, VersionCompat.nausea(), PotionEffectType.DARKNESS)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType nausea = VersionCompat.nausea();
        return nausea != null
                && player.hasPotionEffect(PotionEffectType.BLINDNESS)
                && player.hasPotionEffect(nausea)
                && player.hasPotionEffect(PotionEffectType.DARKNESS);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        int duration = scaledDuration("duration-ticks", 100, context);
        int slownessAmp = getInt("slowness-amplifier", 2) + (context.comboLevel() - 1);
        int fatigueAmp = getInt("mining-fatigue-amplifier", 1) + (context.comboLevel() - 1);

        applyEffect(player, VersionCompat.slowness(), duration, slownessAmp);
        applyEffect(player, VersionCompat.miningFatigue(), duration, fatigueAmp);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SQUID_INK;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_WARDEN_HEARTBEAT;
    }
}
