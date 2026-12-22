package de.marc.arena.api;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Verwaltung von Welt, Lobby und Arenen. Implementiert von de.marc.arena.arena.ArenaManager
 * (Konstruktor: ArenaManager(JavaPlugin plugin)).
 */
public interface ArenaService {

    /** Erstellt/lädt die leere Arena-Welt und baut die Lobby (verteilt über Ticks). onReady läuft danach im Hauptthread. */
    void init(Runnable onReady);

    World world();

    Location lobbySpawn();

    /** Weltpositionen (Blockmitte) aller Lobby-Marker dieses Namens, in Bau-Reihenfolge. */
    java.util.List<Location> lobbyMarkers(String name);

    /** Liegt der Ort im Lobby-Bereich (dort ist kein Schaden möglich)? */
    boolean isInLobby(Location location);

    /** Lobby-Ambiente (Zeit, Wetter, Border) für einen Spieler setzen. */
    void applyLobbyAmbience(Player player);

    List<ArenaInfo> arenas();

    /** Special-Arenen (selten, mit Intro; nicht in Rotation und Arena-Wahl). {@link #byId} findet sie auch. */
    default List<ArenaInfo> specials() { return List.of(); }

    @Nullable ArenaInfo byId(String id);

    /** Nächste Arena der zufälligen Rotation: alle Arenen kommen einmal dran, bevor sich eine wiederholt; nie zweimal hintereinander. */
    ArenaInfo nextInRotation();

    /** Admin: diese Arena kommt als nächste in der Rotation dran. false = unbekannte Id. */
    boolean forceNext(String id);

    /** Baut die Arena (neu) am Slot auf. Alte Blöcke des Slots werden vorher entfernt. onReady im Hauptthread. */
    void prepare(int slot, ArenaInfo arena, Consumer<ArenaInstance> onReady);

    @Nullable ArenaInstance instance(int slot);

    /** Instanz, in deren Bereich der Ort liegt, oder null. */
    @Nullable ArenaInstance instanceAt(Location location);

    /** Stoppt alle laufenden Aufgaben (beim Deaktivieren des Plugins). */
    void shutdown();
}
