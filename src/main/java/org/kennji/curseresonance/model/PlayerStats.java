package org.kennji.curseresonance.model;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerStats {

    private int totalTriggered;
    private int totalReceived;
    private int maxCombo;
    private int currentCombo;
    private int killsWithResonance;
    private int deathsByResonance;
    private int chainsTriggered;
    private final Map<String, Integer> resonanceCounts = new ConcurrentHashMap<>();

    public int getTotalTriggered() {
        return totalTriggered;
    }

    public void setTotalTriggered(int totalTriggered) {
        this.totalTriggered = totalTriggered;
    }

    public void incrementTriggered(String resonanceKey) {
        totalTriggered++;
        resonanceCounts.merge(resonanceKey, 1, Integer::sum);
    }

    public int getTotalReceived() {
        return totalReceived;
    }

    public void setTotalReceived(int totalReceived) {
        this.totalReceived = totalReceived;
    }

    public void incrementReceived() {
        totalReceived++;
    }

    public int getMaxCombo() {
        return maxCombo;
    }

    public void setMaxCombo(int maxCombo) {
        this.maxCombo = maxCombo;
    }

    public int getCurrentCombo() {
        return currentCombo;
    }

    public void recordCombo(int combo) {
        currentCombo = combo;
        if (combo > maxCombo) {
            maxCombo = combo;
        }
    }

    public int getKillsWithResonance() {
        return killsWithResonance;
    }

    public void setKillsWithResonance(int killsWithResonance) {
        this.killsWithResonance = killsWithResonance;
    }

    public void incrementKills() {
        killsWithResonance++;
    }

    public int getDeathsByResonance() {
        return deathsByResonance;
    }

    public void setDeathsByResonance(int deathsByResonance) {
        this.deathsByResonance = deathsByResonance;
    }

    public void incrementDeaths() {
        deathsByResonance++;
    }

    public int getChainsTriggered() {
        return chainsTriggered;
    }

    public void setChainsTriggered(int chainsTriggered) {
        this.chainsTriggered = chainsTriggered;
    }

    public void incrementChains() {
        chainsTriggered++;
    }

    public Map<String, Integer> getResonanceCounts() {
        return resonanceCounts;
    }

    public int getResonanceCount(String key) {
        return resonanceCounts.getOrDefault(key, 0);
    }

    public String getMostTriggeredKey() {
        return resonanceCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("none");
    }
}
