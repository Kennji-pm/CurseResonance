package org.kennji.curseresonance.compat;

import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Field;
import java.util.Locale;

public final class VersionCompat {

    private static final Attribute MAX_HEALTH = resolveAttribute("MAX_HEALTH", "GENERIC_MAX_HEALTH");
    private static final PotionEffectType SLOWNESS = resolveEffect("SLOWNESS", "SLOW");
    private static final PotionEffectType MINING_FATIGUE = resolveEffect("MINING_FATIGUE", "SLOW_DIGGING");
    private static final PotionEffectType NAUSEA = resolveEffect("NAUSEA", "CONFUSION");
    private static final PotionEffectType JUMP_BOOST = resolveEffect("JUMP_BOOST", "JUMP");
    private static final Enchantment VANISHING_CURSE = resolveEnchantment("vanishing_curse", "VANISHING_CURSE");
    private static final Enchantment BINDING_CURSE = resolveEnchantment("binding_curse", "BINDING_CURSE");

    private VersionCompat() {
    }

    public static double getMaxHealth(Player player) {
        if (MAX_HEALTH != null && player.getAttribute(MAX_HEALTH) != null) {
            return player.getAttribute(MAX_HEALTH).getValue();
        }
        return 20.0;
    }

    public static PotionEffectType slowness() {
        return SLOWNESS;
    }

    public static PotionEffectType miningFatigue() {
        return MINING_FATIGUE;
    }

    public static PotionEffectType nausea() {
        return NAUSEA;
    }

    public static PotionEffectType jumpBoost() {
        return JUMP_BOOST;
    }

    public static Enchantment vanishingCurse() {
        return VANISHING_CURSE;
    }

    public static Enchantment bindingCurse() {
        return BINDING_CURSE;
    }

    public static Particle resolveParticle(String name, Particle fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        Particle direct = findEnum(Particle.class, normalized);
        if (direct != null) {
            return direct;
        }
        String alias = switch (normalized) {
            case "WITCH" -> "SPELL_WITCH";
            case "SPELL_WITCH" -> "WITCH";
            case "ITEM_SLIME" -> "SLIME";
            case "SLIME" -> "ITEM_SLIME";
            case "EXPLOSION" -> "EXPLOSION_LARGE";
            case "EXPLOSION_LARGE" -> "EXPLOSION";
            case "SMOKE" -> "SMOKE_NORMAL";
            case "SMOKE_NORMAL" -> "SMOKE";
            case "ENTITY_EFFECT" -> "SPELL_MOB";
            case "SPELL_MOB" -> "ENTITY_EFFECT";
            case "BLOCK" -> "BLOCK_CRACK";
            case "BLOCK_CRACK" -> "BLOCK";
            default -> null;
        };
        Particle mapped = alias != null ? findEnum(Particle.class, alias) : null;
        return mapped != null ? mapped : fallback;
    }

    public static Sound resolveSound(String name, Sound fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        Sound direct = findEnum(Sound.class, normalized);
        if (direct != null) {
            return direct;
        }
        String keyName = normalized.toLowerCase(Locale.ROOT).replace('_', '.');
        NamespacedKey key = NamespacedKey.minecraft(keyName);
        Sound fromRegistry = Registry.SOUNDS.get(key);
        return fromRegistry != null ? fromRegistry : fallback;
    }

    private static Attribute resolveAttribute(String... names) {
        for (String name : names) {
            Attribute value = findEnum(Attribute.class, name);
            if (value != null) {
                return value;
            }
            Attribute reg = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
            if (reg != null) {
                return reg;
            }
        }
        return null;
    }

    private static PotionEffectType resolveEffect(String... names) {
        for (String name : names) {
            PotionEffectType byKey = PotionEffectType.getByKey(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
            if (byKey != null) {
                return byKey;
            }
            PotionEffectType byField = findStaticField(PotionEffectType.class, PotionEffectType.class, name);
            if (byField != null) {
                return byField;
            }
        }
        return null;
    }

    private static Enchantment resolveEnchantment(String keyName, String fieldName) {
        Enchantment byRegistry = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(keyName));
        if (byRegistry != null) {
            return byRegistry;
        }
        return findStaticField(Enchantment.class, Enchantment.class, fieldName);
    }

    private static <E extends Enum<E>> E findEnum(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static <T> T findStaticField(Class<?> owner, Class<T> fieldType, String name) {
        try {
            Field field = owner.getField(name);
            Object value = field.get(null);
            return fieldType.isInstance(value) ? fieldType.cast(value) : null;
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }
}
