package org.kennji.curseresonance.engine;

import org.kennji.curseresonance.CurseResonance;
import org.kennji.curseresonance.resonance.Resonance;
import org.kennji.curseresonance.resonance.impl.*;

import java.util.*;

public final class ResonanceRegistry {

    private final Map<String, Resonance> byKey = new LinkedHashMap<>();

    public void registerDefaults(CurseResonance plugin) {
        byKey.clear();
        register(new TotalDecayResonance(plugin));
        register(new DespairResonance(plugin));
        register(new EndlessHauntingResonance(plugin));
        register(new DestructiveDarknessResonance(plugin));
        register(new FrozenSoulResonance(plugin));
        register(new ToxicCorruptionResonance(plugin));
        register(new VoidErosionResonance(plugin));
        register(new CursedFlameResonance(plugin));
        register(new NightmarePrisonResonance(plugin));
        register(new BloodCurseResonance(plugin));
        register(new FrozenAbyssResonance(plugin));
        register(new SoulDrainResonance(plugin));
        register(new CursedArmorResonance(plugin));
        register(new VenomousLethargyResonance(plugin));
        register(new ShatteredMindResonance(plugin));
    }

    private void register(Resonance resonance) {
        byKey.put(resonance.getKey(), resonance);
    }

    public Collection<Resonance> getAll() {
        return Collections.unmodifiableCollection(byKey.values());
    }

    public List<Resonance> getAllAsList() {
        return new ArrayList<>(byKey.values());
    }

    public Resonance get(String key) {
        if (key == null) {
            return null;
        }
        return byKey.get(key.toLowerCase(Locale.ROOT));
    }

    public Set<String> getKeys() {
        return Collections.unmodifiableSet(byKey.keySet());
    }

    public int size() {
        return byKey.size();
    }
}
