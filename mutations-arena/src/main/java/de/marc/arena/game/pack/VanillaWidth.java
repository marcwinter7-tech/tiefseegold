package de.marc.arena.game.pack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;

/** Näherung der Breiten der Minecraft-Standardschrift (Vorschub in GUI-Pixeln), zum Zentrieren von Text neben Glyphen. */
public final class VanillaWidth {

    private VanillaWidth() {}

    public static int of(int cp) {
        if (cp == ' ') return 4;
        if (cp == '!' || cp == ',' || cp == '.' || cp == ':' || cp == ';' || cp == '|' || cp == 'i' || cp == '\'') return 2;
        if (cp == 'l' || cp == '`') return 3;
        if (cp == 'I' || cp == 't' || cp == '[' || cp == ']' || cp == '"' || cp == '(' || cp == ')' || cp == '*') return 4;
        if (cp == 'f' || cp == 'k' || cp == '<' || cp == '>' || cp == '{' || cp == '}') return 5;
        if (cp == '@' || cp == '~') return 7;
        if (cp < 128) return 6;
        if ("äöüÄÖÜß·–—".indexOf(cp) >= 0) return cp == '·' ? 2 : 6;
        if (cp >= 0xE000 && cp <= 0xF8FF) return 0; // eigene Glyphen: nicht mitzählen
        return 9;
    }

    public static int of(String s, boolean bold) {
        int[] w = {0};
        s.codePoints().forEach(cp -> w[0] += of(cp) + (bold && cp != ' ' ? 1 : 0));
        return w[0];
    }

    /** Breite einer Component (Kinder eingeschlossen, fett berücksichtigt). */
    public static int of(Component c) { return of(c, Style.empty()); }

    private static int of(Component c, Style parent) {
        Style st = parent.merge(c.style());
        int w = 0;
        if (c instanceof TextComponent tc) w += of(tc.content(), st.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE);
        for (Component child : c.children()) w += of(child, st);
        return w;
    }
}
