package de.marc.arena.api;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Sammlung aller Wert-Modifikatoren eines Spielers. Jeder Modifikator hat eine Quelle
 * (z. B. die Mutations-ID oder "shop:schwert"), damit er sauber wieder entfernt werden kann.
 * Zeitlich begrenzte Modifikatoren laufen von selbst ab.
 *
 * Nach Änderungen an Attribut-Werten (MAX_HEALTH, MOVE_SPEED, ...) muss
 * {@link GameContext#refreshStats(org.bukkit.entity.Player)} aufgerufen werden.
 * {@link #addTimed} erledigt das nicht selbst; der Spielkern frischt aber jede Sekunde auf.
 */
public final class PlayerStats {

    private record Modifier(String source, StatType type, double value, long expiresAt) {}

    private final List<Modifier> modifiers = new ArrayList<>();

    /** Dauerhafter Modifikator. */
    public void add(String source, StatType type, double value) {
        modifiers.add(new Modifier(source, type, value, Long.MAX_VALUE));
    }

    /** Modifikator für eine begrenzte Zeit (in Ticks, 20 = 1 Sekunde). */
    public void addTimed(String source, StatType type, double value, long ticks) {
        modifiers.add(new Modifier(source, type, value, System.currentTimeMillis() + ticks * 50L));
    }

    /** Entfernt alle Modifikatoren dieser Quelle. */
    public void removeSource(String source) {
        modifiers.removeIf(m -> m.source.equals(source));
    }

    /** Entfernt alle Modifikatoren, deren Quelle mit dem Präfix beginnt. */
    public void removeSourcePrefix(String prefix) {
        modifiers.removeIf(m -> m.source.startsWith(prefix));
    }

    public boolean hasSource(String source) {
        purge();
        for (Modifier m : modifiers) if (m.source.equals(source)) return true;
        return false;
    }

    /** Summe aller aktiven Modifikatoren dieses Typs. */
    public double get(StatType type) {
        purge();
        double sum = 0;
        for (Modifier m : modifiers) if (m.type == type) sum += m.value;
        return sum;
    }

    public Map<StatType, Double> snapshot() {
        purge();
        Map<StatType, Double> map = new EnumMap<>(StatType.class);
        for (Modifier m : modifiers) map.merge(m.type, m.value, Double::sum);
        return map;
    }

    public void clear() { modifiers.clear(); }

    private void purge() {
        long now = System.currentTimeMillis();
        Iterator<Modifier> it = modifiers.iterator();
        while (it.hasNext()) if (it.next().expiresAt <= now) it.remove();
    }
}
