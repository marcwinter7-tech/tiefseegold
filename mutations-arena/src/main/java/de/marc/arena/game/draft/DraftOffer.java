package de.marc.arena.game.draft;

import de.marc.arena.api.Mutation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Die drei Karten eines Spielers in einem Draft. */
public final class DraftOffer {

    private final int number;
    private final List<Mutation> cards = new ArrayList<>();
    private final Set<String> seen = new HashSet<>();
    private int freeRerolls;
    private int rerollsUsed;
    private String chosenId;
    /** Pack-Optik: Aufdeck-Animation für die aktuellen Karten schon gezeigt. */
    private boolean revealed;
    /** Admin-Draft: alle Karten in dieser Seltenheit (null = Tabelle). */
    private de.marc.arena.api.Rarity forced;

    public DraftOffer(int number, int freeRerolls) {
        this.number = number;
        this.freeRerolls = freeRerolls;
    }

    public int number() { return number; }
    public de.marc.arena.api.Rarity forced() { return forced; }
    public void setForced(de.marc.arena.api.Rarity forced) { this.forced = forced; }
    /** Admin: genau diese Karte in der Mitte (Animation ansehen). */
    private String forcedCard;
    public String forcedCard() { return forcedCard; }
    public void setForcedCard(String id) { this.forcedCard = id; }
    /** Prototypen (nur Metadaten lesen, nie binden). */
    public List<Mutation> cards() { return cards; }
    public Set<String> seen() { return seen; }
    public int freeRerolls() { return freeRerolls; }
    public void useFreeReroll() { freeRerolls--; rerollsUsed++; }
    public void countReroll() { rerollsUsed++; }
    public int rerollsUsed() { return rerollsUsed; }
    public boolean chosen() { return chosenId != null; }
    public String chosenId() { return chosenId; }
    public void choose(String id) { this.chosenId = id; }
    public boolean revealed() { return revealed; }
    public void setRevealed(boolean revealed) { this.revealed = revealed; }
}
