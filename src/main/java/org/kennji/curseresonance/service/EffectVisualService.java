package org.kennji.curseresonance.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;

import java.util.Locale;

public final class EffectVisualService {

    private final CurseResonance plugin;

    public EffectVisualService(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void playScreenPulse(Player player) {
        if (!plugin.getConfigManager().isScreenPulseEnabled()) {
            return;
        }
        int duration = plugin.getConfigManager().getScreenPulseDurationTicks();
        player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, duration, 0, false, false, false));
    }

    public void playSpiral(Player player, Particle particle, int durationTicks, double radius) {
        if (!plugin.getConfigManager().isParticlesEnabled()) {
            return;
        }
        double[] angle = {0.0};
        int[] tick = {0};
        BukkitTask[] holder = new BukkitTask[1];
        holder[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || tick[0] >= durationTicks) {
                holder[0].cancel();
                return;
            }
            Location center = player.getLocation().add(0, 0.8, 0);
            for (int i = 0; i < 2; i++) {
                double a = angle[0] + i * Math.PI;
                Location loc = center.clone().add(Math.cos(a) * radius, (tick[0] % 16) * 0.08, Math.sin(a) * radius);
                player.getWorld().spawnParticle(particle, loc, 1, 0.02, 0.02, 0.02, 0.0);
            }
            angle[0] += Math.PI / 6.0;
            tick[0] += 2;
        }, 0L, 2L);
    }

    public void playRing(Player player, Particle particle, double maxRadius) {
        if (!plugin.getConfigManager().isParticlesEnabled()) {
            return;
        }
        int points = 16;
        double[] radius = {0.6};
        BukkitTask[] holder = new BukkitTask[1];
        holder[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || radius[0] > maxRadius) {
                holder[0].cancel();
                return;
            }
            Location center = player.getLocation().add(0, 0.9, 0);
            for (int i = 0; i < points; i++) {
                double a = (2.0 * Math.PI / points) * i;
                Location loc = center.clone().add(Math.cos(a) * radius[0], 0, Math.sin(a) * radius[0]);
                player.getWorld().spawnParticle(particle, loc, 1, 0.02, 0.02, 0.02, 0.0);
            }
            radius[0] += 0.6;
        }, 0L, 2L);
    }

    public void playChainEffect(Player player, String effectType) {
        if (effectType == null || effectType.equalsIgnoreCase("NONE")) {
            return;
        }
        float volMult = plugin.getConfigManager().getSoundVolumeMultiplier();
        Location loc = player.getLocation().add(0, 1.0, 0);

        switch (effectType.toUpperCase(Locale.ROOT)) {
            case "EXPLOSION" -> {
                if (plugin.getConfigManager().isParticlesEnabled()) {
                    Particle burst = VersionCompat.resolveParticle("FLAME", Particle.CRIT);
                    playRing(player, burst, 3.0);
                }
                if (plugin.getConfigManager().isSoundsEnabled()) {
                    Sound sound = VersionCompat.resolveSound("ENTITY_GENERIC_EXPLODE", Sound.ENTITY_WITHER_AMBIENT);
                    player.getWorld().playSound(loc, sound, 0.55f * volMult, 0.9f);
                }
            }
            case "FREEZE" -> {
                if (plugin.getConfigManager().isParticlesEnabled()) {
                    Particle snow = VersionCompat.resolveParticle("SNOWFLAKE", Particle.CRIT);
                    playSpiral(player, snow, 20, 0.9);
                }
                if (plugin.getConfigManager().isSoundsEnabled()) {
                    Sound sound = VersionCompat.resolveSound("BLOCK_GLASS_BREAK", Sound.ENTITY_PLAYER_HURT);
                    player.getWorld().playSound(loc, sound, 0.6f * volMult, 0.65f);
                }
            }
            case "POISON_CLOUD" -> {
                if (plugin.getConfigManager().isParticlesEnabled()) {
                    Particle slime = VersionCompat.resolveParticle("ITEM_SLIME", Particle.CRIT);
                    playRing(player, slime, 2.5);
                }
                if (plugin.getConfigManager().isSoundsEnabled()) {
                    Sound sound = VersionCompat.resolveSound("ENTITY_SPIDER_AMBIENT", Sound.ENTITY_PLAYER_HURT);
                    player.getWorld().playSound(loc, sound, 0.6f * volMult, 0.6f);
                }
            }
            case "FIRE_TRAIL" -> {
                if (plugin.getConfigManager().isParticlesEnabled()) {
                    Particle soulFire = VersionCompat.resolveParticle("SOUL_FIRE_FLAME", Particle.FLAME);
                    playSpiral(player, soulFire, 20, 0.85);
                }
                if (plugin.getConfigManager().isSoundsEnabled()) {
                    Sound sound = VersionCompat.resolveSound("ENTITY_BLAZE_AMBIENT", Sound.ENTITY_PLAYER_HURT);
                    player.getWorld().playSound(loc, sound, 0.55f * volMult, 0.8f);
                }
            }
            case "WITHER_STORM" -> {
                if (plugin.getConfigManager().isParticlesEnabled()) {
                    Particle sculk = VersionCompat.resolveParticle("SCULK_SOUL", Particle.SMOKE);
                    playRing(player, sculk, 3.6);
                }
                if (plugin.getConfigManager().isSoundsEnabled()) {
                    Sound sound = VersionCompat.resolveSound("ENTITY_WITHER_SPAWN", Sound.ENTITY_WITHER_AMBIENT);
                    player.getWorld().playSound(loc, sound, 0.45f * volMult, 0.65f);
                }
            }
            default -> {
            }
        }
    }
}
