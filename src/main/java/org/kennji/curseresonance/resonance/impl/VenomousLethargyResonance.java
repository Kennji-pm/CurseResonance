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

public final class VenomousLethargyResonance extends AbstractResonance {

    public VenomousLethargyResonance(CurseResonance plugin) {
        super(plugin, "venomous-lethargy");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(PotionEffectType.POISON, VersionCompat.slowness())
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType slowness = VersionCompat.slowness();
        return slowness != null
                && player.hasPotionEffect(PotionEffectType.POISON)
                && player.hasPotionEffect(slowness);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double damage = scaledDamage(player, "damage-percent", 0.025, context);
        int duration = scaledDuration("duration-ticks", 80, context);
        int weaknessAmp = getInt("weakness-amplifier", 1) + (context.comboLevel() - 1);
        int slownessAmp = getInt("slowness-amplifier", 1) + (context.comboLevel() - 1);

        dealDamage(player, damage);
        applyEffect(player, PotionEffectType.WEAKNESS, duration, weaknessAmp);
        applyEffect(player, VersionCompat.slowness(), duration, slownessAmp);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.ITEM_SLIME;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_SLIME_SQUISH;
    }
}
