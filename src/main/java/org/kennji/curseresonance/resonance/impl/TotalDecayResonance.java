package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Set;

public final class TotalDecayResonance extends AbstractResonance {

    public TotalDecayResonance(CurseResonance plugin) {
        super(plugin, "total-decay");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Set.of(PotionEffectType.POISON, PotionEffectType.WITHER);
    }

    @Override
    public boolean canActivate(Player player) {
        return player.hasPotionEffect(PotionEffectType.POISON)
                && player.hasPotionEffect(PotionEffectType.WITHER);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double totalDamage = scaledDamage(player, "damage-percent", 0.04, context);
        int dotTicks = Math.max(1, getInt("dot-ticks", 3));
        long interval = Math.max(1L, getInt("dot-interval-ticks", 15));
        double damagePerTick = totalDamage / dotTicks;

        dealDamage(player, damagePerTick);
        playVisuals(player, context);

        if (dotTicks <= 1) {
            return;
        }

        int[] count = {1};
        BukkitTask[] holder = new BukkitTask[1];
        holder[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || player.isDead() || count[0] >= dotTicks) {
                holder[0].cancel();
                return;
            }
            dealDamage(player, damagePerTick);
            count[0]++;
        }, interval, interval);
        trackTask(player, holder[0]);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SOUL_FIRE_FLAME;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.ENTITY_WITHER_AMBIENT;
    }
}
