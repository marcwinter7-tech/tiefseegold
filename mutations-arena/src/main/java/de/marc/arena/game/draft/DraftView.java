package de.marc.arena.game.draft;

/** Gemeinsame Schnittstelle der Draft-Menüs (alte Optik {@link DraftMenu}, Pack-Optik {@link PackDraftMenu}). */
public interface DraftView {

    /** Karten oder Partner-Anzeige haben sich geändert (z. B. Reroll). */
    void refresh();

    /**
     * Karte wurde gewählt. true = das Menü kümmert sich selbst ums Schließen (Auswahl-Animation),
     * false = sofort schließen.
     */
    boolean onChosen(int index);

    /** Läuft gerade die Auswahl-Animation (Menü schließt gleich von selbst)? */
    default boolean closing() { return false; }
}
