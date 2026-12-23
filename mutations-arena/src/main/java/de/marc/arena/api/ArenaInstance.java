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

    /** Hinweis für alle außerhalb des Kampfplatzes (MiniMessage). */
    String ringWarning();

    /** Zufälliger begehbarer Punkt (fester Boden, Luft darüber) innerhalb des Rings, z. B. für Goldhaufen. */
    Location randomPointInRing();

    /** Tiefster Y-Wert, unter dem ein Spieler als "rausgefallen" gilt und ausscheidet. */
    double voidY();

    /** Ereignis/Arena-Laune nach Id auslösen (siehe ArenaEvent.META). @return false, wenn unbekannt oder keine Runde läuft */
    default boolean triggerEvent(String id) { return false; }

    /**
     * Spielt das Intro einer Special-Arena für diese Spieler ab (Zuschauer-Kamera). done läuft einmal am Ende – auch wenn übersprungen wird.
     * @return Dauer in Ticks, 0 = diese Arena hat kein Intro (done läuft dann nicht)
     */
    default int playIntro(Collection<Player> players, Runnable done) { return 0; }
    /** Kleinster Ring-Radius dieser Arena. */
    default double ringMin() { return 4.0; }
    /** Laufendes Intro sofort beenden (done läuft). */
    default void skipIntro() {}
    /** Laufendes Intro abbrechen, ohne done aufzurufen (Match beendet). */
    default void cancelIntro() {}
    /** Spieler, der während des Intros dazukommt. */
    default void joinIntro(Player p) {}

    /** Tödlicher Schaden: rettet die Arena diesen Spieler (z. B. Wiedergeburt im Phönixhorst)? */
    default boolean rescue(Player p) { return false; }
    /** Unverwundbar durch die Arena. */
    default boolean shielded(Player p) { return false; }
    /** Gerade aus dem Kampf genommen (liegt in Asche): teilt keinen Schaden aus. */
    default boolean resting(Player p) { return false; }

    /** Ob gerade ein Ereignis-Flag aktiv ist (z. B. "blutmond", "schwerelos"). */
    default boolean hasFlag(String flag) { return false; }
}
