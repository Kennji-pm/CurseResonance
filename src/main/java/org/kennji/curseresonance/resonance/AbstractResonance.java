package org.kennji.curseresonance.resonance;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.compat.VersionCompat;
import org.kennji.curseresonance.engine.ResonanceContext;

import java.util.Collections;
import java.util.Set;

public abstract class AbstractResonance implements Resonance {

    protected final CurseResonance plugin;
    private final String key;

    protected AbstractResonance(CurseResonance plugin, String key) {
        this.plugin = plugin;
        this.key = key;
    }

    @Override
    public String getKey() {
        return key;
    }

    @Override
    public boolean isEnabled() {
        return plugin.getConfigManager().isResonanceEnabled(key);
    }

    @Override
    public boolean isEquipmentBased() {
        return false;
    }

    @Override
    public Set<PotionEffectType> getRequiredEffects() {
        return Collections.emptySet();
    }

    protected ConfigurationSection section() {
        return plugin.getConfigManager().getResonanceSection(key);
    }

    protected double getDouble(String path, double fallback) {
        ConfigurationSection sec = section();
        return sec != null ? sec.getDouble(path, fallback) : fallback;
    }

    protected int getInt(String path, int fallback) {
        ConfigurationSection sec = section();
        return sec != null ? sec.getInt(path, fallback) : fallback;
    }

    protected boolean getBoolean(String path, boolean fallback) {
        ConfigurationSection sec = section();
        return sec != null ? sec.getBoolean(path, fallback) : fallback;
    }

    protected double scaledDamage(Player player, String percentKey, double fallbackPercent, ResonanceContext context) {
        double maxHealth = VersionCompat.getMaxHealth(player);
        double base = maxHealth * Math.max(0.0, getDouble(percentKey, fallbackPercent));
        return Math.max(0.0, base * context.damageMultiplier());
    }

    protected int scaledDuration(String durationKey, int fallbackTicks, ResonanceContext context) {
        int base = Math.max(1, getInt(durationKey, fallbackTicks));
        return Math.max(1, (int) Math.round(base * context.durationMultiplier()));
    }

    protected void applyEffect(Player player, PotionEffectType type, int duration, int amplifier) {
        if (type == null || duration <= 0) {
            return;
        }
        player.addPotionEffect(new PotionEffect(type, duration, Math.max(0, amplifier), false, true, true));
    }

    protected void dealDamage(Player player, double amount) {
        if (amount <= 0.0 || player.isDead()) {
            return;
        }
        plugin.getResonanceEngine().markResonanceDamage(player.getUniqueId(), key);
        int previousNoDamageTicks = player.getNoDamageTicks();
        player.setNoDamageTicks(0);
        try {
            player.damage(amount);
        } finally {
            if (!player.isDead() && previousNoDamageTicks > 0) {
                player.setNoDamageTicks(Math.max(player.getNoDamageTicks(), previousNoDamageTicks));
            }
        }
        plugin.getPvPService().applySharedDamage(player, amount);
    }

    protected void trackTask(Player player, BukkitTask task) {
        plugin.getResonanceEngine().trackTask(player.getUniqueId(), key, task);
    }

    protected void playVisuals(Player player, ResonanceContext context) {
        if (plugin.getConfigManager().isParticlesEnabled()) {
            double intensity = plugin.getConfigManager().getParticleIntensity();
            String typeName = section() != null ? section().getString("particle.type") : null;
            Particle particle = VersionCompat.resolveParticle(typeName, defaultParticle());
            int count = Math.max(1, (int) Math.round(getInt("particle.count", 14) * intensity));
            double ox = getDouble("particle.offset-x", 0.4);
            double oy = getDouble("particle.offset-y", 0.6);
            double oz = getDouble("particle.offset-z", 0.4);
            double speed = getDouble("particle.speed", 0.02);
            player.getWorld().spawnParticle(particle, player.getLocation().add(0, 1.0, 0), count, ox, oy, oz, speed);

            if (plugin.getConfigManager().isSpiralOnCombo()
                    && context.comboLevel() >= plugin.getConfigManager().getMinComboForSpiral()) {
                plugin.getEffectVisualService().playSpiral(player, particle, 16, 0.75);
            }
        }

        if (plugin.getConfigManager().isSoundsEnabled()) {
            String soundName = section() != null ? section().getString("sound.type") : null;
            Sound sound = VersionCompat.resolveSound(soundName, defaultSound());
            float volume = (float) getDouble("sound.volume", 0.55) * plugin.getConfigManager().getSoundVolumeMultiplier();
            float pitch = (float) getDouble("sound.pitch", 0.65);
            if (volume > 0.0f) {
                player.getWorld().playSound(player.getLocation(), sound, volume, pitch);
            }
        }

        if (plugin.getConfigManager().isScreenPulseEnabled()
                && context.comboLevel() >= plugin.getConfigManager().getScreenPulseMinCombo()) {
            plugin.getEffectVisualService().playScreenPulse(player);
        }
    }

    protected abstract Particle defaultParticle();

    protected abstract Sound defaultSound();
}
