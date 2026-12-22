package de.marc.arena.api;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

/** Katalog aller Mutationen. Gefüllt von de.marc.arena.mutation.MutationCatalog.registerAll(registry). */
public final class MutationRegistry {

    private final Map<String, Supplier<? extends Mutation>> factories = new LinkedHashMap<>();
    private final Map<String, Mutation> prototypes = new LinkedHashMap<>();

    public void register(Supplier<? extends Mutation> factory) {
        Mutation prototype = factory.get();
        if (prototypes.containsKey(prototype.id())) {
            throw new IllegalStateException("Doppelte Mutations-ID: " + prototype.id());
        }
        factories.put(prototype.id(), factory);
        prototypes.put(prototype.id(), prototype);
    }

    /** Neue, ungebundene Instanz für einen Spieler. */
    public Mutation create(String id) {
        Supplier<? extends Mutation> f = factories.get(id);
        if (f == null) throw new IllegalArgumentException("Unbekannte Mutation: " + id);
        return f.get();
    }

    /** Nur zum Lesen der Metadaten (nie binden!). */
    public Mutation prototype(String id) { return prototypes.get(id); }

    public Collection<Mutation> all() { return Collections.unmodifiableCollection(prototypes.values()); }

    public List<Mutation> byRarity(Rarity rarity) {
        List<Mutation> list = new ArrayList<>();
        for (Mutation m : prototypes.values()) if (m.rarity() == rarity) list.add(m);
        return list;
    }

    /**
     * Zieht eine zufällige Mutation der Seltenheit, die nicht in exclude steht und im Modus erlaubt ist.
     * Gibt null zurück, wenn keine passt.
     */
    public Mutation roll(Rarity rarity, ArenaMode mode, Set<String> exclude, Random random) {
        List<Mutation> pool = new ArrayList<>();
        for (Mutation m : prototypes.values()) {
            if (m.rarity() == rarity && m.availableIn(mode) && !exclude.contains(m.id())) pool.add(m);
        }
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    /** Wie {@link #roll}, aber jede Karte zählt mit ihrem Gewicht (z. B. kürzlich gesehene fast gar nicht). */
    public Mutation roll(Rarity rarity, ArenaMode mode, Set<String> exclude, Random random, java.util.function.ToDoubleFunction<Mutation> weight) {
        List<Mutation> pool = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double sum = 0;
        for (Mutation m : prototypes.values()) {
            if (m.rarity() != rarity || !m.availableIn(mode) || exclude.contains(m.id())) continue;
            double w = Math.max(1e-6, weight.applyAsDouble(m));
            pool.add(m);
            weights.add(w);
            sum += w;
        }
        if (pool.isEmpty()) return null;
        double r = random.nextDouble() * sum;
        for (int i = 0; i < pool.size(); i++) {
            r -= weights.get(i);
            if (r <= 0) return pool.get(i);
        }
        return pool.get(pool.size() - 1);
    }

    public int size() { return prototypes.size(); }
}
