package org.kennji.curseresonance.model;

import java.util.List;

public record ChainDefinition(
        String key,
        List<String> sequence,
        double damageMultiplier,
        double durationMultiplier,
        String effect,
        String bossBarColor
) {
}
