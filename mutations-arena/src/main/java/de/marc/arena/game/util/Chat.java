package de.marc.arena.game.util;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.function.Predicate;

/**
 * Chat-Nachrichten des Spiels. Während eines Matches bleibt der Chat standardmäßig ruhig (Nutzerwunsch):
 * alles Wichtige steht in Titel, Actionbar, Bossbar und Seitenleiste. Befehlsantworten gehen weiter direkt raus.
 */
public final class Chat {
    private Chat() {}

    /** config: chat.match-nachrichten: false -> true hier */
    public static volatile boolean quietInMatch = true;
    /** Ob ein Spieler gerade in einem Match steckt (vom GameManager gesetzt). */
    public static Predicate<Player> inMatch = p -> false;

    public static boolean quiet(Player p) { return quietInMatch && p != null && inMatch.test(p); }

    public static void send(Player p, Component c) {
        if (p == null || quiet(p)) return;
        p.sendMessage(c);
    }
}
