package de.marc.arena.game.shop;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gekaufte Ausrüstung eines Spielers: Stufen dauerhafter Gegenstände/Verbesserungen und
 * Bestände an Verbrauchsgütern. Wird bei jedem Rundenstart als Inventar angelegt.
 */
public final class Loadout {

    private final Map<String, Integer> levels = new HashMap<>();
    private final Map<String, Integer> consumables = new LinkedHashMap<>();

    public Loadout() {
        levels.put(ShopCatalog.SWORD, 1); // Holzschwert gratis
    }

    public int level(String id) { return levels.getOrDefault(id, 0); }

    public void setLevel(String id, int level) {
        if (level <= 0) levels.remove(id); else levels.put(id, level);
    }

    public boolean has(String id) { return level(id) > 0; }

    public int consumable(String id) { return consumables.getOrDefault(id, 0); }

    public void setConsumable(String id, int count) {
        if (count <= 0) consumables.remove(id); else consumables.put(id, count);
    }

    public void addConsumable(String id, int count) { setConsumable(id, consumable(id) + count); }

    public Map<String, Integer> consumables() { return Collections.unmodifiableMap(consumables); }

    public Map<String, Integer> levels() { return Collections.unmodifiableMap(levels); }
}
