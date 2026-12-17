package de.marc.arena.mutation;

import de.marc.arena.api.MutationRegistry;
import de.marc.arena.mutation.cards.CommonCards;
import de.marc.arena.mutation.cards.CursedCards;
import de.marc.arena.mutation.cards.SecretCards;
import de.marc.arena.mutation.cards.EpicCards;
import de.marc.arena.mutation.cards.LegendaryCards;
import de.marc.arena.mutation.cards.MythicCards;
import de.marc.arena.mutation.cards.RareCards;
import de.marc.arena.mutation.cards.UncommonCards;

/** Einstieg: registriert alle Mutationen, sortiert nach Seltenheit. */
public final class MutationCatalog {

    private MutationCatalog() {}

    public static void registerAll(MutationRegistry registry) {
        CommonCards.register(registry);
        UncommonCards.register(registry);
        RareCards.register(registry);
        EpicCards.register(registry);
        LegendaryCards.register(registry);
        MythicCards.register(registry);
        CursedCards.register(registry);
        SecretCards.register(registry);
    }
}
