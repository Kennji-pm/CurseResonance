package org.kennji.curseresonance.util;

import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class EffectUtil {

    private static final Set<String> NEGATIVE_KEYS = Set.of(
            "poison",
            "wither",
            "weakness",
            "slowness",
            "slow",
            "mining_fatigue",
            "slow_digging",
            "blindness",
            "nausea",
            "confusion",
            "hunger",
            "darkness",
            "unluck",
            "levitation",
            "bad_omen",
            "oozing",
            "infested",
            "weaving",
            "wind_charged"
    );

    private EffectUtil() {
    }

    public static boolean isNegative(PotionEffectType type) {
        if (type == null) {
            return false;
        }
        return NEGATIVE_KEYS.contains(type.getKey().getKey().toLowerCase(Locale.ROOT));
    }

    public static int clearNegativeEffects(Player player) {
        List<PotionEffectType> toRemove = new ArrayList<>();
        for (PotionEffect effect : player.getActivePotionEffects()) {
            if (isNegative(effect.getType())) {
                toRemove.add(effect.getType());
            }
        }
        for (PotionEffectType type : toRemove) {
            player.removePotionEffect(type);
        }
        return toRemove.size();
    }
}
