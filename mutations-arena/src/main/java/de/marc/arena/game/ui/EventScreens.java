package de.marc.arena.game.ui;

import de.marc.arena.arena.SlotInstance;
import de.marc.arena.arena.event.ArenaEvent;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Darstellung der Arena-Events (abgenommenes Design „Arena-Events – Minecraft-Fassung“). */
public final class EventScreens implements ArenaEvent.Host {
    private final GameManager manager;

    public EventScreens(GameManager manager) { this.manager = manager; }

    public static void install(GameManager manager) {
        ArenaEvent.host = new EventScreens(manager);
        ArenaEvent.packActive = Screen::pack;
    }

    @Override
    public void announce(SlotInstance arena, ArenaEvent.Meta m, List<Player> viewers) {
        Component name = Component.text(m.name().toUpperCase(java.util.Locale.GERMAN), m.color(), TextDecoration.BOLD);
        for (Player p : viewers) {
            boolean pack = Screen.pack(p);
            if (pack) {
                // kompakt in der Mitte: Name in Untertitelgröße, Beschreibung klein darunter – kein großes Banner
                Screen.title(p, Component.empty(), compact(m), 4, 56, 12);
                Screen.sound(p, m.laune() ? "event.laune" : "event.alarm", 1f, 1f);
                de.marc.arena.game.util.Chat.send(p, Component.text().append(Screen.glyph("chat_ev_" + m.id(), null)).append(Component.text(" "))
                        .append(Component.text(m.laune() ? "Arena-Laune: " : "Ereignis: ", m.color()))
                        .append(Component.text(m.sub(), NamedTextColor.WHITE)).build());
            } else {
                Screen.title(p, Component.empty(), Component.text().append(name).append(Component.text("  " + m.sub(), NamedTextColor.WHITE)).build(), 4, 50, 12);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, m.laune() ? 0.6f : 1.2f);
                de.marc.arena.game.util.Chat.send(p, Component.text("◆ " + (m.laune() ? "Arena-Laune: " : "Ereignis: "), m.color())
                        .append(Component.text(m.sub(), NamedTextColor.WHITE)));
            }
        }
    }

    /** Zwei zentrierte Zeilen im Untertitel (versetzte Alphabete aus dem Pack). */
    private static Component compact(ArenaEvent.Meta m) {
        de.marc.arena.game.pack.Glyphs g = Screen.g();
        de.marc.arena.game.pack.Glyphs.Line name = g.line("ev_name"), sub = g.line("ev_sub");
        if (name == null || sub == null) return Component.text(m.name() + " – " + m.sub(), m.color());
        String n = m.name().toUpperCase(java.util.Locale.GERMAN), d = m.sub();
        int w1 = name.width(n), w2 = sub.width(d);
        int x1 = -w1 / 2, after1 = x1 + w1;
        int x2 = -w2 / 2, after2 = x2 + w2;
        return Component.text()
                .append(Component.text(g.space(x1) + name.translate(n), m.color()))
                .append(Component.text(g.space(x2 - after1) + sub.translate(d), NamedTextColor.WHITE))
                .append(Component.text(g.space(-after2)))
                .build();
    }

    @Override
    public void warnSecond(SlotInstance arena, ArenaEvent.Meta m, List<Player> viewers, int secondsLeft) {
        if (secondsLeft <= 0) return;
        for (Player p : viewers) if (Screen.pack(p)) Screen.sound(p, "event.tick", 0.7f, 1f);
    }

    @Override
    public void activate(SlotInstance arena, ArenaEvent.Meta m, List<Player> viewers) {}

    @Override
    public void end(SlotInstance arena, ArenaEvent.Meta m, List<Player> viewers) {
        for (Player p : viewers) {
            de.marc.arena.game.util.Chat.send(p, Component.text(m.name() + " ist vorbei.", NamedTextColor.GRAY));
            if (Screen.pack(p)) Screen.sound(p, "event.end", 0.6f, 1f);
        }
    }

    @Override
    public int giveGold(Player p, int amount, String reason) {
        Match match = manager.match();
        if (match == null) return 0;
        ArenaPlayer ap = match.player(p);
        if (ap == null) return 0;
        int g = match.context().giveGold(ap, amount, reason, false);
        return g;
    }
}
