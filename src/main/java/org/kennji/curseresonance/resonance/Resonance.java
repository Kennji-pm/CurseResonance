package org.kennji.curseresonance.resonance;

import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.kennji.curseresonance.engine.ResonanceContext;

import java.util.Set;

public interface Resonance {

    String getKey();

    boolean isEnabled();

    boolean isEquipmentBased();

    Set<PotionEffectType> getRequiredEffects();

    boolean canActivate(Player player);

    void apply(Player player, ResonanceContext context);

    default void onDeactivate(Player player) {
    }

    default boolean couldActivate(Set<PotionEffectType> activeEffects) {
        Set<PotionEffectType> required = getRequiredEffects();
        if (required.isEmpty()) {
            return true;
        }
        for (PotionEffectType type : required) {
            if (activeEffects.contains(type)) {
                return true;
            }
        }
        return false;
    }
}
