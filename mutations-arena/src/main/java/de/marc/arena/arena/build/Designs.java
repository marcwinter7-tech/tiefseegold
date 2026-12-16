package de.marc.arena.arena.build;

import de.marc.arena.arena.build.designs.*;

import java.util.List;

/** Verzeichnis aller Arena-Baupläne (und der Lobby). */
public final class Designs {
    private Designs() {}

    public static List<ArenaDesign> arenas() {
        return List.of(new Saeulenhalle(), new SchwebendeInseln(), new Lavagrube(), new Labyrinth(), new Eisfeld(), new UnterwasserDom(), new Pilzwald(), new AmethystHoehle(), new Netherfestung(), new Kirschgarten(), new TiefeStadt(), new Endinsel(), new Friedhof(), new Elderwald());
    }

    public static ArenaDesign lobby() {
        return new Lobby();
    }
}
