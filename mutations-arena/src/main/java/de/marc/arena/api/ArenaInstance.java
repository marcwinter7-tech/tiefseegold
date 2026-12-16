package de.marc.arena.api;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

/** Eine aufgebaute Arena an einem Slot (Platz in der Welt). Implementiert vom Paket arena. */
public interface ArenaInstance {

    ArenaInfo arena();
    /** 0..3; im 2v2 wird nur Slot 0 benutzt, im FFA mit 4 Spielern Slot 0 und 1 gleichzeitig. */
    int slot();
    Location center();

    /**
     * Startpunkte für eine Seite. sides = Anzahl Seiten in dieser Runde (2 oder 3),
     * side = 0..sides-1, count = Spieler auf dieser Seite. Blickrichtung zur Mitte.
     */
    List<Location> spawns(int side, int sides, int count);

    /** Liegt der Ort innerhalb des Arena-Bereichs (Bauvolumen)? */
    boolean contains(Location location);

    /**
     * Rundenstart: Spieler wurden bereits teleportiert. Startet Feuerring/Border-Countdown,
     * Arena-Ereignisse und Ambiente (Zeit, Wetter, Partikel) für diese Spieler.
     */
    void startRound(Collection<Player> fighters);

    /** Rundenende: Ring, Ereignisse und Spieler-Border stoppen, Ambiente zurücksetzen. */
    void stopRound();

    /** Aktueller Ring-Radius (Blöcke vom Mittelpunkt). */
    double ringRadius();

    boolean insideRing(Location location);

    /** Zufälliger begehbarer Punkt (fester Boden, Luft darüber) innerhalb des Rings, z. B. für Goldhaufen. */
    Location randomPointInRing();

    /** Tiefster Y-Wert, unter dem ein Spieler als "rausgefallen" gilt und ausscheidet. */
    double voidY();

    /** Ereignis/Arena-Laune nach Id auslösen (siehe ArenaEvent.META). @return false, wenn unbekannt oder keine Runde läuft */
    default boolean triggerEvent(String id) { return false; }

    /** Ob gerade ein Ereignis-Flag aktiv ist (z. B. "blutmond", "schwerelos"). */
    default boolean hasFlag(String flag) { return false; }
}
