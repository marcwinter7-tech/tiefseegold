package de.marc.arena.mutation.core;

import de.marc.arena.api.Rarity;
import de.marc.arena.api.StatType;
import org.bukkit.Material;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reine Werte-Karte: setzt beim Ziehen feste Werte. Optional mit kleinem Zusatz über Unterklassen.
 * Beispiel: {@code new StatMutation("dicke-haut", "Dicke Haut", COMMON, Material.LEATHER, "...", "verteidigung")
 * .with(StatType.MAX_HEALTH, 2)}.
 */
public class StatMutation extends ArenaMutation {

    private final Map<StatType, Double> values = new EnumMap<>(StatType.class);

    public StatMutation(String id, String name, Rarity rarity, Material icon, String description, String... tags) {
        super(id, name, rarity, icon, description, tags);
    }

    public StatMutation with(StatType type, double value) {
        values.merge(type, value, Double::sum);
        return this;
    }

    public Map<StatType, Double> values() { return values; }

    @Override
    public void onAcquire() {
        values.forEach(this::stat);
        refresh();
    }
}
