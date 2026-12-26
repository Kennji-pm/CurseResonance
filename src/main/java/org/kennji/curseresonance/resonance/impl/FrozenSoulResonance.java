package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class FrozenSoulResonance extends AbstractResonance {

    public FrozenSoulResonance(CurseResonance plugin) {
        super(plugin, "frozen-soul");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(VersionCompat.slowness(), VersionCompat.miningFatigue())
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType slowness = VersionCompat.slowness();
        PotionEffectType fatigue = VersionCompat.miningFatigue();
        return slowness != null && fatigue != null
                && player.hasPotionEffect(slowness)
                && player.hasPotionEffect(fatigue);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        int duration = scaledDuration("duration-ticks", 80, context);
        int slownessAmp = getInt("slowness-amplifier", 2) + (context.comboLevel() - 1);

        applyEffect(player, VersionCompat.slowness(), duration, slownessAmp);
        if (getBoolean("jump-reduction", true)) {
            PotionEffectType jump = VersionCompat.jumpBoost();
            if (jump != null) {
                player.addPotionEffect(new PotionEffect(jump, duration, 250, false, false, false));
            }
        }
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SNOWFLAKE;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.BLOCK_GLASS_BREAK;
    }
}
