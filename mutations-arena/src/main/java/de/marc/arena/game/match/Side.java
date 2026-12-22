package de.marc.arena.game.match;

import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/** Eine Seite: im 2v2 ein Team, im FFA ein einzelner Spieler. Hat Leben und Niederlagen-Serie. */
public final class Side {

    public enum Color {
        RED("Rot", NamedTextColor.RED, Material.RED_WOOL, Material.RED_STAINED_GLASS_PANE),
        BLUE("Blau", NamedTextColor.BLUE, Material.BLUE_WOOL, Material.BLUE_STAINED_GLASS_PANE),
        GREEN("Grün", NamedTextColor.GREEN, Material.LIME_WOOL, Material.LIME_STAINED_GLASS_PANE),
        YELLOW("Gelb", NamedTextColor.YELLOW, Material.YELLOW_WOOL, Material.YELLOW_STAINED_GLASS_PANE),
        GRAY("Grau", NamedTextColor.GRAY, Material.LIGHT_GRAY_WOOL, Material.LIGHT_GRAY_STAINED_GLASS_PANE);

        public final String german;
        public final NamedTextColor text;
        public final Material wool;
        public final Material pane;
        Color(String german, NamedTextColor text, Material wool, Material pane) {
            this.german = german; this.text = text; this.wool = wool; this.pane = pane;
        }
        public String tag() { return "<" + text.toString() + ">"; }
    }

    private final int index;
    private final Color color;
    private final boolean team;
    private final List<ArenaPlayer> members = new ArrayList<>();
    private int lives;
    private int lossStreak;
    private int roundsWon;
    /** Runde des Ausscheidens (0 = noch dabei) und Leben unmittelbar davor – für die Rangfolge am Matchende. */
    private int outRound, livesBeforeOut;
    /** KI-Seite aus Trainingsgegnern (Solo-Training), hat keine Spieler. */
    private boolean ai;
    private String aiName;

    public Side(int index, Color color, boolean team, int lives) {
        this.index = index;
        this.color = color;
        this.team = team;
        this.lives = lives;
    }

    public int index() { return index; }
    public boolean isAi() { return ai; }
    public void setAi(String name) { this.ai = true; this.aiName = name; }
    public Color color() { return color; }
    public boolean isTeam() { return team; }
    public List<ArenaPlayer> members() { return members; }
    public int lives() { return lives; }
    public void setLives(int lives) { this.lives = Math.max(0, lives); }
    public boolean eliminated() { return lives <= 0; }
    public int lossStreak() { return lossStreak; }
    public void setLossStreak(int lossStreak) { this.lossStreak = lossStreak; }
    public int roundsWon() { return roundsWon; }
    public void addRoundWon() { roundsWon++; }
    public void markOut(int round, int livesBefore) { if (outRound == 0) { outRound = round; livesBeforeOut = livesBefore; } }
    /** Wer noch lebt, steht vor allen Ausgeschiedenen; danach zählt, wer länger überlebt hat. */
    public int survivedRounds() { return eliminated() ? (outRound == 0 ? -1 : outRound) : Integer.MAX_VALUE; }
    public int finalLives() { return eliminated() ? livesBeforeOut : lives; }

    /** Reiner Name ohne Farbe, z. B. "Team Rot" oder der Spielername. */
    public String plainName() {
        if (ai) return aiName;
        if (team || members.isEmpty()) return "Team " + color.german;
        return members.get(0).name();
    }

    /** Name mit Farb-Tag (MiniMessage). */
    public String displayName() { return color.tag() + plainName() + "<reset>"; }

    public String teamKey() { return "ma_side_" + index; }

    @Override public String toString() { return Text.plain(displayName()); }
}
