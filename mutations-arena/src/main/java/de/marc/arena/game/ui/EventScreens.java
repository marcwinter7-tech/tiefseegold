package de.marc.arena.game.ui;

import de.marc.arena.arena.SlotInstance;
import de.marc.arena.arena.event.ArenaEvent;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.VanillaWidth;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Darstellung der Arena-Events (abgenommenes Design „Arena-Events – Minecraft-Fassung“). */
public final class EventScreens implements ArenaEvent.Host {
    /** Abstand der Zeitleiste zum Rand des Feldes (wie eventart.panel). */
    private static final int BAR_X = 3;
    private final GameManager manager;

    public EventScreens(GameManager manager) { this.manager = manager; }

    public static void install(GameManager manager) {
        ArenaEvent.host = new EventScreens(manager);
        ArenaEvent.packActive = Screen::pack;
    }

    @Override
    public void announce(SlotInstance arena, ArenaEvent.Meta m, List<Player> viewers) {
        for (Player p : viewers) {
            boolean pack = Screen.pack(p);
            if (pack) {
                Screen.sound(p, m.laune() ? "event.laune" : "event.alarm", 1f, 1f);
                de.marc.arena.game.util.Chat.send(p, Component.text().append(Screen.glyph("chat_ev_" + m.id(), null)).append(Component.text(" "))
                        .append(Component.text(m.laune() ? "Arena-Laune: " : "Ereignis: ", m.color()))
                        .append(Component.text(m.sub(), NamedTextColor.WHITE)).build());
            } else {
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, m.laune() ? 0.6f : 1.2f);
                de.marc.arena.game.util.Chat.send(p, Component.text("◆ " + (m.laune() ? "Arena-Laune: " : "Ereignis: "), m.color())
                        .append(Component.text(m.sub(), NamedTextColor.WHITE)));
            }
        }
    }

    /** Fertig gezeichnetes Feld aus dem Pack; das Plugin ergänzt nur den Countdown und die Füllung der Zeitleiste. */
    @Override
    public Component panel(ArenaEvent.Meta m, boolean big, int secs, float left) {
        de.marc.arena.game.pack.Glyphs g = Screen.g();
        de.marc.arena.game.pack.Glyphs.Glyph back = g.glyph((big ? "ev_big_" : "ev_small_") + m.id());
        if (back == null) return ArenaEvent.Host.super.panel(m, big, secs, left);
        int w = back.width(), pen = back.advance();
        TextComponent.Builder b = Component.text().append(PackItems.glyphs(back.chars()));
        StringBuilder fill = new StringBuilder(g.space(BAR_X - pen));
        pen = BAR_X;
        int px = Math.round((w - 2 * BAR_X) * left);
        for (int bit = 128; bit > 0; bit >>= 1) {
            if ((px & bit) == 0) continue;
            de.marc.arena.game.pack.Glyphs.Glyph part = g.glyph((big ? "ev_fill_big_" : "ev_fill_small_") + bit);
            if (part == null) continue;
            fill.append(part.chars()).append(g.space(bit - part.advance()));
            pen += bit;
        }
        b.append(PackItems.glyphs(fill.toString()).color(m.color()));
        if (big && secs > 0) {
            Component count = Component.text(" in " + secs + " s", NamedTextColor.WHITE);
            b.append(Screen.space(back.x() - pen)).append(count);
            pen = back.x() + VanillaWidth.of(count);
        }
        return b.append(Screen.space(w - pen)).build();   // Gesamtbreite = Feldbreite, damit es mittig sitzt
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

    @Override public void flash(Player p, int rgb, double strength) {
        if (!Screen.pack(p)) return;
        String g = strength < .38 ? "fs_white35" : strength < .45 ? "fs_white40" : "fs_white50";
        Screen.title(p, Screen.overlay(g, net.kyori.adventure.text.format.TextColor.color(rgb)), net.kyori.adventure.text.Component.empty(), 0, 1, 18);
    }

    @Override public void black(Player p, int in, int stay, int out) {
        if (Screen.pack(p)) Screen.title(p, Screen.overlay("fs_black", null), net.kyori.adventure.text.Component.empty(), in, stay, out);
    }
}
