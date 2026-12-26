package org.kennji.curseresonance.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ColorUtil {

    private static final Pattern HEX_TAG = Pattern.compile("<#([A-Fa-f0-9]{6})>");
    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private ColorUtil() {
    }

    public static Component component(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String normalized = normalizeHexTags(input);
        return AMPERSAND.deserialize(normalized);
    }

    public static Component itemComponent(String input) {
        return component(input).decoration(TextDecoration.ITALIC, false);
    }

    public static List<Component> itemComponents(List<String> lines) {
        return lines.stream().map(ColorUtil::itemComponent).toList();
    }

    public static String legacy(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return LegacyComponentSerializer.legacySection().serialize(component(input));
    }

    private static String normalizeHexTags(String input) {
        Matcher matcher = HEX_TAG.matcher(input);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, Matcher.quoteReplacement("&#" + matcher.group(1)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
