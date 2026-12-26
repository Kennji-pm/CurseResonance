package org.kennji.curseresonance.config;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.util.ColorUtil;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class MessageManager {

    private final CurseResonance plugin;
    private File messagesFile;
    private FileConfiguration config;

    public MessageManager(CurseResonance plugin) {
        this.plugin = plugin;
    }

    public void load() {
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        reload();
    }

    public void reload() {
        config = YamlConfiguration.loadConfiguration(messagesFile);
        InputStream stream = plugin.getResource("messages.yml");
        if (stream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)
            );
            config.setDefaults(defaults);
        }
    }

    public String getRaw(String path, Map<String, String> placeholders) {
        String raw = config.getString(path, "");
        String prefix = config.getString("prefix", "");
        raw = raw.replace("{prefix}", prefix);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            raw = raw.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return raw;
    }

    public String get(String path) {
        return get(path, Map.of());
    }

    public String get(String path, Map<String, String> placeholders) {
        return ColorUtil.legacy(getRaw(path, placeholders));
    }

    public Component component(String path) {
        return component(path, Map.of());
    }

    public Component component(String path, Map<String, String> placeholders) {
        return ColorUtil.component(getRaw(path, placeholders));
    }

    public List<Component> components(String path, Map<String, String> placeholders) {
        String prefix = config.getString("prefix", "");
        return config.getStringList(path).stream().map(line -> {
            String value = line.replace("{prefix}", prefix);
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                value = value.replace("{" + entry.getKey() + "}", entry.getValue());
            }
            return ColorUtil.component(value);
        }).toList();
    }

    public List<String> getRawList(String path, Map<String, String> placeholders) {
        String prefix = config.getString("prefix", "");
        return config.getStringList(path).stream().map(line -> {
            String value = line.replace("{prefix}", prefix);
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                value = value.replace("{" + entry.getKey() + "}", entry.getValue());
            }
            return value;
        }).toList();
    }

    public void send(CommandSender target, String path) {
        send(target, path, Map.of());
    }

    public void send(CommandSender target, String path, Map<String, String> placeholders) {
        String raw = getRaw(path, placeholders);
        if (!raw.isEmpty()) {
            target.sendMessage(ColorUtil.component(raw));
        }
    }

    public String getResonanceName(String key) {
        return getRaw("resonance." + key + ".name", Map.of());
    }

    public String getResonanceTrigger(String key) {
        return getRaw("resonance." + key + ".trigger", Map.of());
    }

    public String getResonanceEffect(String key) {
        return getRaw("resonance." + key + ".effect", Map.of());
    }

    public String getChainName(String key) {
        String name = getRaw("chain." + key, Map.of());
        return name.isEmpty() ? key : name;
    }
}
