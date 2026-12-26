package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Set;

public final class SoulDrainResonance extends AbstractResonance {

    public SoulDrainResonance(CurseResonance plugin) {
        super(plugin, "soul-drain");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Set.of(PotionEffectType.WITHER, PotionEffectType.BLINDNESS);
    }

    @Override
    public boolean canActivate(Player player) {
        return player.hasPotionEffect(PotionEffectType.WITHER)
                && player.hasPotionEffect(PotionEffectType.BLINDNESS);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double drain = scaledDamage(player, "drain-percent", 0.05, context);
        double healMult = Math.max(0.0, getDouble("attacker-heal-multiplier", 1.0));

        dealDamage(player, drain);
        plugin.getPvPService().healAttacker(player, drain * healMult);
        playVisuals(player, context);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SOUL;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_WARDEN_SONIC_BOOM;
    }
}
