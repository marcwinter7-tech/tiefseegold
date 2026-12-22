package de.marc.arena.mutation.core;

import org.bukkit.entity.Player;

/**
 * Bildschirm-Effekte, die nur das Ressourcenpaket kann (Entwicklungs-Animation, Bluescreen).
 * Der Spielkern hängt seine Umsetzung ein; ohne sie bleiben Partikel und Klänge der Karten.
 */
public interface Showpiece {

    /** Karte entwickelt sich mitten im Match weiter. stage = neue Stufe (1 oder 2). */
    void evolved(Player owner, String cardId, int stage);

    /** Bildfehler über den ganzen Bildschirm. */
    void bluescreen(Player victim, int ticks);

    Showpiece[] HOOK = {null};

    static void playEvolved(Player owner, String cardId, int stage) { if (HOOK[0] != null) HOOK[0].evolved(owner, cardId, stage); }

    static void playBluescreen(Player victim, int ticks) { if (HOOK[0] != null) HOOK[0].bluescreen(victim, ticks); }
}
