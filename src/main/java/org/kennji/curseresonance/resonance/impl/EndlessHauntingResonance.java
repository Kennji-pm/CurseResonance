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
import java.util.stream.Stream;

public final class EndlessHauntingResonance extends AbstractResonance {

    public EndlessHauntingResonance(CurseResonance plugin) {
        super(plugin, "endless-haunting");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(PotionEffectType.BLINDNESS, VersionCompat.slowness(), PotionEffectType.WEAKNESS)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType slowness = VersionCompat.slowness();
        return slowness != null
                && player.hasPotionEffect(PotionEffectType.BLINDNESS)
                && player.hasPotionEffect(slowness)
                && player.hasPotionEffect(PotionEffectType.WEAKNESS);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        int duration = scaledDuration("duration-ticks", 100, context);
        int nauseaAmp = getInt("nausea-amplifier", 0);
        int hungerAmp = getInt("hunger-amplifier", 1) + (context.comboLevel() - 1);

        applyEffect(player, VersionCompat.nausea(), duration, nauseaAmp);
        applyEffect(player, PotionEffectType.HUNGER, duration, hungerAmp);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.WARPED_SPORE;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_PHANTOM_AMBIENT;
    }
}
