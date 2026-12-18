package de.marc.arena.game.util;

import de.marc.arena.api.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Text-Hilfen: MiniMessage, Lore ohne Kursiv, Zeilenumbruch mit Erhalt der Formatierung. */
public final class Text {

    public static final MiniMessage MM = MiniMessage.miniMessage();
    public static final String PREFIX = "<dark_gray>[<gradient:#ff5f6d:#ffc371>Arena</gradient><dark_gray>]</dark_gray> <gray>";

    private Text() {}

    public static Component mm(String miniMessage) {
        try {
            return MM.deserialize(miniMessage);
        } catch (Exception e) {
            return Component.text(miniMessage);
        }
    }

    /** Chat-Nachricht mit Präfix. */
    public static Component msg(String miniMessage) { return mm(PREFIX + miniMessage); }

    /** Eine Lore-Zeile: nicht kursiv, Standardfarbe grau. */
    public static Component lore(String miniMessage) {
        return mm(miniMessage).applyFallbackStyle(Style.style(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
    }

    /** Ein Item-Name: nicht kursiv, Standardfarbe weiß. */
    public static Component name(String miniMessage) {
        return mm(miniMessage).applyFallbackStyle(Style.style(NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false));
    }

    public static Component noItalic(Component c) {
        return c.applyFallbackStyle(Style.style().decoration(TextDecoration.ITALIC, false).build());
    }

    /** Freitext (z. B. Spielernamen) sicher in MiniMessage einsetzen. */
    public static String escape(String s) { return s == null ? "" : MM.escapeTags(s); }

    public static String plain(Component c) { return PlainTextComponentSerializer.plainText().serialize(c); }

    public static String plain(String miniMessage) { return plain(mm(miniMessage)); }

    public static String hex(TextColor color) { return "<" + color.asHexString() + ">"; }

    public static String color(Rarity rarity) { return hex(rarity.color()); }

    /** "★★★☆☆☆" in Seltenheitsfarbe. */
    public static String stars(Rarity rarity) {
        if (rarity == Rarity.CURSED) return "<gradient:#8BFF3A:#2E5E12>☠ VERFLUCHT ☠</gradient>";
        if (rarity == Rarity.SECRET) return "<gradient:#FF6BD5:#FFE14D:#4DFFF3:#8B7BFF>✦✦✦ SECRET ✦✦✦</gradient>";
        StringBuilder sb = new StringBuilder(color(rarity));
        for (int i = 1; i <= 6; i++) {
            if (i == rarity.tier() + 1) sb.append("<dark_gray>");
            sb.append(i <= rarity.tier() ? "★" : "☆");
        }
        return sb.toString();
    }

    /** Zahl mit höchstens einer Nachkommastelle, deutsches Komma. */
    public static String num(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) return String.valueOf((long) Math.rint(value));
        return String.format(Locale.GERMANY, "%.1f", value);
    }

    public static String percent(double fraction) { return num(fraction * 100) + " %"; }

    /** m:ss */
    public static String time(int seconds) {
        seconds = Math.max(0, seconds);
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }

    /**
     * Bricht einen MiniMessage-Text nach sichtbarer Länge um. Farben/Formatierungen bleiben
     * über die Zeilen hinweg erhalten. Explizite Zeilenumbrüche (\n oder &lt;br&gt;) werden beachtet.
     */
    public static List<Component> wrap(String miniMessage, int width, TextColor defaultColor) {
        Component root = mm(miniMessage);
        List<Run> runs = new ArrayList<>();
        flatten(root, Style.style(defaultColor).decoration(TextDecoration.ITALIC, false), runs);
        List<Component> lines = new ArrayList<>();
        List<Run> line = new ArrayList<>();
        int lineLen = 0;
        // Wörter (inkl. Stil-Segmenten) bilden
        List<List<Run>> words = new ArrayList<>();
        List<Run> word = new ArrayList<>();
        for (Run r : runs) {
            StringBuilder cur = new StringBuilder();
            for (char ch : r.text.toCharArray()) {
                if (ch == ' ' || ch == '\n') {
                    if (cur.length() > 0) { word.add(new Run(cur.toString(), r.style)); cur.setLength(0); }
                    if (!word.isEmpty()) { words.add(word); word = new ArrayList<>(); }
                    if (ch == '\n') words.add(null); // Zeilenumbruch-Marke
                } else {
                    cur.append(ch);
                }
            }
            if (cur.length() > 0) word.add(new Run(cur.toString(), r.style));
        }
        if (!word.isEmpty()) words.add(word);

        for (List<Run> w : words) {
            if (w == null) {
                lines.add(build(line));
                line = new ArrayList<>();
                lineLen = 0;
                continue;
            }
            int len = 0;
            for (Run r : w) len += r.text.length();
            if (lineLen > 0 && lineLen + 1 + len > width) {
                lines.add(build(line));
                line = new ArrayList<>();
                lineLen = 0;
            }
            if (lineLen > 0) {
                line.add(new Run(" ", w.get(0).style));
                lineLen++;
            }
            line.addAll(w);
            lineLen += len;
        }
        if (!line.isEmpty()) lines.add(build(line));
        return lines;
    }

    private record Run(String text, Style style) {}

    private static Component build(List<Run> runs) {
        Component c = Component.empty().decoration(TextDecoration.ITALIC, false);
        for (Run r : runs) c = c.append(Component.text(r.text, r.style));
        return c;
    }

    private static void flatten(Component c, Style parent, List<Run> out) {
        Style style = parent.merge(c.style());
        String text;
        if (c instanceof TextComponent tc) text = tc.content();
        else if (c.children().isEmpty()) text = PlainTextComponentSerializer.plainText().serialize(c);
        else text = "";
        if (!text.isEmpty()) out.add(new Run(text, style));
        if (c instanceof TextComponent) {
            for (Component child : c.children()) flatten(child, style, out);
        }
    }
}
