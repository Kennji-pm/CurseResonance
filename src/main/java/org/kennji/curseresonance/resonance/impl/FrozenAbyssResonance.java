package org.kennji.curseresonance.resonance.impl;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.engine.ResonanceContext;
import org.kennji.curseresonance.resonance.AbstractResonance;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class FrozenAbyssResonance extends AbstractResonance {

    public FrozenAbyssResonance(CurseResonance plugin) {
        super(plugin, "frozen-abyss");
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Stream.of(VersionCompat.slowness(), PotionEffectType.DARKNESS)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean canActivate(Player player) {
        PotionEffectType slowness = VersionCompat.slowness();
        return slowness != null
                && player.hasPotionEffect(slowness)
                && player.hasPotionEffect(PotionEffectType.DARKNESS);
    }

    @Override
    public void apply(Player player, ResonanceContext context) {
        double damage = scaledDamage(player, "damage-percent", 0.02, context);
        int freezeTicks = scaledDuration("freeze-duration-ticks", 40, context);
        Location anchor = player.getLocation().clone();

        dealDamage(player, damage);
        playVisuals(player, context);

        int[] elapsed = {0};
        BukkitTask[] holder = new BukkitTask[1];
        holder[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || player.isDead() || elapsed[0] >= freezeTicks) {
                holder[0].cancel();
                return;
            }
            player.setVelocity(new Vector(0, 0, 0));
            if (player.getWorld().equals(anchor.getWorld()) && player.getLocation().distanceSquared(anchor) > 0.25) {
                Location back = anchor.clone();
                back.setYaw(player.getLocation().getYaw());
                back.setPitch(player.getLocation().getPitch());
                player.teleport(back);
            }
            if (plugin.getConfigManager().isParticlesEnabled()) {
                Particle snow = VersionCompat.resolveParticle("SNOWFLAKE", Particle.CRIT);
                player.getWorld().spawnParticle(snow, player.getLocation().add(0, 0.9, 0), 3, 0.25, 0.35, 0.25, 0.01);
            }
            elapsed[0] += 2;
        }, 0L, 2L);
        trackTask(player, holder[0]);
    }

    @Override
    protected Particle defaultParticle() {
        return Particle.SNOWFLAKE;
    }

    @Override
    protected Sound defaultSound() {
        return Sound.BLOCK_POWDER_SNOW_STEP;
    }
}
