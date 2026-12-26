package org.kennji.curseresonance.config;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.util.ColorUtil;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class GuiConfig {

    private final CurseResonance plugin;
    private File file;
    private FileConfiguration config;

    public GuiConfig(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void load() {
        file = new File(plugin.getDataFolder(), "gui.yml");
        if (!file.exists()) {
            plugin.saveResource("gui.yml", false);
        }
        reload();
    }

    public void reload() {
        config = YamlConfiguration.loadConfiguration(file);
        InputStream stream = plugin.getResource("gui.yml");
        if (stream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)
            );
            config.setDefaults(defaults);
        }
    }

    public Component getTitle() {
        return ColorUtil.component(config.getString("title", "&8CurseResonance &8• &dMenu"));
    }

    public int getSize() {
        int raw = config.getInt("size", 54);
        int clamped = Math.max(9, Math.min(54, raw));
        return (clamped / 9) * 9;
    }

    public Material getFillerMaterial() {
        return resolveMaterial(config.getString("filler"), Material.GRAY_STAINED_GLASS_PANE);
    }

    public int getSlot(String path, int fallback) {
        return config.getInt(path + ".slot", fallback);
    }

    public Material getMaterial(String path, Material fallback) {
        return resolveMaterial(config.getString(path + ".material"), fallback);
    }

    public Component getName(String path, String fallback) {
        return ColorUtil.itemComponent(config.getString(path + ".name", fallback));
    }

    public List<Component> getLore(String path) {
        return ColorUtil.itemComponents(config.getStringList(path + ".lore"));
    }

    public List<String> getResonanceLoreTemplate() {
        return config.getStringList("resonance-lore");
    }

    public String getStatusText(boolean enabled) {
        return config.getString(enabled ? "status.enabled" : "status.disabled",
                enabled ? "&aEnabled" : "&cDisabled");
    }

    public String getAdminHint() {
        return config.getString("admin-hint", "&8Click to toggle.");
    }

    public int getResonanceSlot(String key, int fallback) {
        return config.getInt("items." + key + ".slot", fallback);
    }

    public Material getResonanceMaterial(String key, Material fallback) {
        return resolveMaterial(config.getString("items." + key + ".material"), fallback);
    }

    private Material resolveMaterial(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material material = Material.matchMaterial(name.trim());
        return material != null ? material : fallback;
    }
}
