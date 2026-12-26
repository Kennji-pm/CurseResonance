package org.kennji.curseresonance.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.kennji.curseresonance.CurseResonance;

import java.util.List;

public final class ConfigManager {

    private final CurseResonance plugin;

    public ConfigManager(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
    }

    public void reload() {
        plugin.reloadConfig();
    }

    public void save() {
        plugin.saveConfig();
    }

    public FileConfiguration raw() {
        return plugin.getConfig();
    }

    public boolean isDebug() {
        return raw().getBoolean("general.debug", false);
    }

    public boolean isUpdateCheckerEnabled() {
        return raw().getBoolean("update-checker.enabled", true);
    }

    public boolean isUpdateNotifyConsole() {
        return raw().getBoolean("update-checker.notify-console", true);
    }

    public boolean isUpdateNotifyIngame() {
        return raw().getBoolean("update-checker.notify-ingame", true);
    }

    public boolean isWorldAllowed(String worldName) {
        List<String> allowed = raw().getStringList("general.allowed-worlds");
        if (allowed.isEmpty()) {
            return false;
        }
        return allowed.contains("*") || allowed.contains(worldName);
    }

    public long getCheckDelayTicks() {
        return Math.max(1L, raw().getLong("general.check-delay-ticks", 3L));
    }

    public long getEquipmentCheckIntervalTicks() {
        return Math.max(5L, raw().getLong("general.equipment-check-interval-ticks", 20L));
    }

    public long getActiveTickIntervalTicks() {
        return Math.max(10L, raw().getLong("general.active-tick-interval-ticks", 40L));
    }

    public boolean isRepeatWhileActiveEnabled() {
        return raw().getBoolean("general.repeat-while-active", true);
    }

    public long getCleanupIntervalTicks() {
        return Math.max(20L, raw().getLong("general.cleanup-interval-ticks", 40L));
    }

    public long getGlobalCooldownMs() {
        return Math.max(0L, raw().getLong("general.global-cooldown-ms", 4000L));
    }

    public boolean isResonanceEnabled(String key) {
        return raw().getBoolean("resonances." + key + ".enabled", true);
    }

    public void setResonanceEnabled(String key, boolean enabled) {
        raw().set("resonances." + key + ".enabled", enabled);
        save();
    }

    public long getResonanceCooldownMs(String key) {
        long specific = raw().getLong("resonances." + key + ".cooldown-ms", -1L);
        return specific >= 0L ? specific : getGlobalCooldownMs();
    }

    public String getResonanceBossBarColor(String key) {
        return raw().getString("resonances." + key + ".bossbar-color", getDefaultBossBarColor());
    }

    public ConfigurationSection getResonanceSection(String key) {
        return raw().getConfigurationSection("resonances." + key);
    }

    public boolean isChatNotificationEnabled() {
        return raw().getBoolean("notifications.chat.enabled", false);
    }

    public long getChatCooldownMs() {
        return Math.max(0L, raw().getLong("notifications.chat.cooldown-ms", 6000L));
    }

    public boolean isDeactivationChatEnabled() {
        return raw().getBoolean("notifications.chat.show-deactivation", false);
    }

    public boolean isActionBarEnabled() {
        return raw().getBoolean("notifications.actionbar.enabled", true);
    }

    public long getActionBarIntervalTicks() {
        return Math.max(10L, raw().getLong("notifications.actionbar.update-interval-ticks", 20L));
    }

    public long getActionBarDurationTicks() {
        return Math.max(20L, raw().getLong("notifications.actionbar.display-duration-ticks", 80L));
    }

    public boolean isBossBarEnabled() {
        return raw().getBoolean("notifications.bossbar.enabled", true);
    }

    public long getBossBarCooldownMs() {
        return Math.max(0L, raw().getLong("notifications.bossbar.cooldown-ms", 3000L));
    }

    public int getBossBarDurationTicks() {
        return Math.max(10, raw().getInt("notifications.bossbar.duration-ticks", 60));
    }

    public String getDefaultBossBarColor() {
        return raw().getString("notifications.bossbar.default-color", "RED");
    }

    public String getBossBarStyle() {
        return raw().getString("notifications.bossbar.style", "SEGMENTED_10");
    }

    public boolean isPerResonanceBossBarColor() {
        return raw().getBoolean("notifications.bossbar.per-resonance-color", true);
    }

    public boolean isTitleEnabled() {
        return raw().getBoolean("notifications.title.enabled", true);
    }

    public boolean isTitleForResonances() {
        return raw().getBoolean("notifications.title.for-resonances", false);
    }

    public boolean isTitleForChains() {
        return raw().getBoolean("notifications.title.for-chains", true);
    }

    public long getTitleCooldownMs() {
        return Math.max(0L, raw().getLong("notifications.title.cooldown-ms", 8000L));
    }

    public int getTitleFadeIn() {
        return Math.max(0, raw().getInt("notifications.title.fade-in", 5));
    }

    public int getTitleStay() {
        return Math.max(10, raw().getInt("notifications.title.stay", 35));
    }

    public int getTitleFadeOut() {
        return Math.max(0, raw().getInt("notifications.title.fade-out", 10));
    }

    public boolean isParticlesEnabled() {
        return raw().getBoolean("visuals.particles.enabled", true);
    }

    public double getParticleIntensity() {
        return Math.max(0.1, raw().getDouble("visuals.particles.intensity", 0.75));
    }

    public boolean isSpiralOnCombo() {
        return raw().getBoolean("visuals.particles.spiral-on-combo", true);
    }

    public int getMinComboForSpiral() {
        return Math.max(2, raw().getInt("visuals.particles.min-combo-for-spiral", 2));
    }

    public boolean isSoundsEnabled() {
        return raw().getBoolean("visuals.sounds.enabled", true);
    }

    public float getSoundVolumeMultiplier() {
        return (float) Math.max(0.0, Math.min(2.0, raw().getDouble("visuals.sounds.volume-multiplier", 0.65)));
    }

    public boolean isScreenPulseEnabled() {
        return raw().getBoolean("visuals.screen-pulse.enabled", true);
    }

    public int getScreenPulseMinCombo() {
        return Math.max(1, raw().getInt("visuals.screen-pulse.min-combo", 3));
    }

    public int getScreenPulseDurationTicks() {
        return Math.max(4, raw().getInt("visuals.screen-pulse.duration-ticks", 10));
    }

    public boolean isComboEnabled() {
        return raw().getBoolean("mechanics.combo.enabled", true);
    }

    public int getComboMaxStacks() {
        return Math.max(1, raw().getInt("mechanics.combo.max-stacks", 5));
    }

    public long getComboResetMs() {
        return Math.max(1L, raw().getLong("mechanics.combo.reset-seconds", 25L)) * 1000L;
    }

    public double getComboDamagePerStack() {
        return Math.max(0.0, raw().getDouble("mechanics.combo.damage-per-stack", 0.15));
    }

    public double getComboDurationPerStack() {
        return Math.max(0.0, raw().getDouble("mechanics.combo.duration-per-stack", 0.15));
    }

    public boolean isImmunityEnabled() {
        return raw().getBoolean("mechanics.immunity.enabled", true);
    }

    public long getImmunityDurationMs() {
        return Math.max(0L, raw().getLong("mechanics.immunity.duration-ms", 3000L));
    }

    public boolean isImmunityNotify() {
        return raw().getBoolean("mechanics.immunity.notify", false);
    }

    public boolean isStackingEnabled() {
        return raw().getBoolean("mechanics.stacking.enabled", true);
    }

    public int getStackingMinResonances() {
        return Math.max(2, raw().getInt("mechanics.stacking.min-resonances", 2));
    }

    public double getStackingBonusDamagePercent() {
        return Math.max(0.0, raw().getDouble("mechanics.stacking.bonus-damage-percent", 0.01));
    }

    public double getStackingMaxBonusPercent() {
        return Math.max(0.0, raw().getDouble("mechanics.stacking.max-bonus-percent", 0.04));
    }

    public boolean isStackingNotify() {
        return raw().getBoolean("mechanics.stacking.notify", false);
    }

    public boolean isChainEnabled() {
        return raw().getBoolean("mechanics.chain.enabled", true);
    }

    public long getChainWindowMs() {
        return Math.max(1L, raw().getLong("mechanics.chain.window-seconds", 8L)) * 1000L;
    }

    public boolean isChainBonusAppliedToNext() {
        return raw().getBoolean("mechanics.chain.apply-bonus-to-next", true);
    }

    public ConfigurationSection getChainDefinitionsSection() {
        return raw().getConfigurationSection("mechanics.chain.definitions");
    }

    public long getAttackerExpireMs() {
        return Math.max(1L, raw().getLong("pvp.attacker-expire-seconds", 10L)) * 1000L;
    }

    public boolean isSharedDamageEnabled() {
        return raw().getBoolean("pvp.attacker-shared-damage.enabled", true);
    }

    public double getSharedDamagePercent() {
        return Math.max(0.0, Math.min(1.0, raw().getDouble("pvp.attacker-shared-damage.percent", 0.15)));
    }

    public boolean isSharedDamageNotify() {
        return raw().getBoolean("pvp.attacker-shared-damage.notify", false);
    }

    public boolean isKillBonusEnabled() {
        return raw().getBoolean("pvp.kill-bonus.enabled", false);
    }

    public List<String> getKillBonusCommands() {
        return raw().getStringList("pvp.kill-bonus.commands");
    }
}
