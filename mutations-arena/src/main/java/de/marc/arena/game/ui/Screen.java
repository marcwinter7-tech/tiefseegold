package de.marc.arena.game.ui;

import de.marc.arena.game.pack.Glyphs;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.pack.VanillaWidth;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;

/**
 * Bausteine für Vollbild-Einblendungen mit Pack-Glyphen (Title/Untertitel/Chat).
 * Überlagerungen (Band, Strahlen, Plakette) haben Vorschub 0 und liegen mittig über dem Text.
 */
public final class Screen {
    private Screen() {}

    public static Glyphs g() { return PackService.glyphs(); }

    public static boolean pack(Player p) { return PackService.active(p) && g().loaded(); }

    /** Glyph ohne Vorschub, mittig an der aktuellen Stiftposition (optional eingefärbt). */
    public static Component overlay(String name, TextColor tint) {
        Glyphs.Glyph gl = g().glyph(name);
        if (gl == null) return Component.empty();
        int adv = gl.advance();
        String s = g().space(-(adv / 2)) + gl.chars() + g().space(-(adv - adv / 2));
        Component c = PackItems.glyphs(s);
        return tint == null ? c : c.color(tint);
    }

    /** Glyph mit normalem Vorschub (z. B. Herzen, Ziffern in einer Zeile). */
    public static Component glyph(String name, TextColor tint) {
        Glyphs.Glyph gl = g().glyph(name);
        if (gl == null) return Component.empty();
        Component c = PackItems.glyphs(gl.chars());
        return tint == null ? c : c.color(tint);
    }

    public static Component space(int px) { return PackItems.glyphs(g().space(px)); }

    /** Legt Überlagerungen mittig hinter/über einen Text: [Abstand w/2][Überlagerungen][Abstand -w/2][Text]. */
    public static Component behind(Component text, Component... overlays) {
        int w = text == null ? 0 : VanillaWidth.of(text);
        TextComponent.Builder b = Component.text().append(space(w / 2));
        for (Component o : overlays) b.append(o);
        b.append(space(-(w / 2)));
        if (text != null) b.append(text);
        return b.build();
    }

    public static Title.Times ticks(int in, int stay, int out) {
        return Title.Times.times(Duration.ofMillis(in * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(out * 50L));
    }

    public static void title(Player p, Component title, Component sub, int in, int stay, int out) {
        p.showTitle(Title.title(title == null ? Component.empty() : title, sub == null ? Component.empty() : sub, ticks(in, stay, out)));
    }

    public static void sound(Player p, String key, float vol, float pitch) { PackService.sound(p, key, vol, pitch); }
}
