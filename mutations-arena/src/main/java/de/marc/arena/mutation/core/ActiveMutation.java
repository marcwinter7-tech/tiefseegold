package de.marc.arena.mutation.core;

import de.marc.arena.api.MutationKind;
import de.marc.arena.api.Rarity;
import org.bukkit.Material;

/** Basis für aktive Mutationen (Fähigkeits-Item, Rechtsklick = {@link #onActivate()}). */
public abstract class ActiveMutation extends ArenaMutation {

    protected ActiveMutation(String id, String name, Rarity rarity, Material icon, String description,
                             int cooldownSeconds, String... tags) {
        super(id, name, rarity, icon, description, MutationKind.ACTIVE, cooldownSeconds, tags);
    }

    @Override
    public final boolean onActivate() {
        if (!fighting()) return false;
        return activate();
    }

    /** true = Fähigkeit ausgelöst (Abklingzeit startet). */
    protected abstract boolean activate();

    /** Kurze Meldung, warum nichts passiert ist; gibt false zurück. */
    protected final boolean fail(String why) {
        bar("<red>" + why);
        return false;
    }

    protected final boolean noTarget() { return fail("Kein Ziel in Reichweite!"); }
}
