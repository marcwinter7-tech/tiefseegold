package de.marc.arena.game.ui;

import de.marc.arena.api.ArenaMode;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.match.Side;
import de.marc.arena.game.util.Text;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Seitenleiste pro Spieler und Namensfarben über Scoreboard-Teams. */
public final class ScoreboardView {

    private static final int MAX_LINES = 15;

    private final Match match;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    public ScoreboardView(Match match) { this.match = match; }

    public void attach(Player p) {
        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = sb.registerNewObjective("marena", Criteria.DUMMY,
                Text.mm("<gradient:#ff5f6d:#ffc371><bold>MUTATIONSARENA</bold></gradient>"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.numberFormat(NumberFormat.blank());
        boards.put(p.getUniqueId(), sb);
        p.setScoreboard(sb);
        updateTeams(p, sb);
        render(p, sb);
    }

    public void detach(Player p) {
        if (boards.remove(p.getUniqueId()) != null && p.isOnline()) {
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public void update() {
        for (Map.Entry<UUID, Scoreboard> e : boards.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) continue;
            updateTeams(p, e.getValue());
            render(p, e.getValue());
        }
    }

    /**
     * Wer selbst in der Arena steht, sieht nur die Namensschilder der eigenen Seite. In Lobby und Vorbereitung und
     * beim Zuschauen sind alle Namen da. Jeder hat eine eigene Tafel, darum lässt sich das je Spieler einstellen.
     */
    private boolean hidesNames(Player viewer) {
        Phase phase = match.phase();
        if (phase != Phase.ANNOUNCE && phase != Phase.COMBAT) return false;
        ArenaPlayer self = match.player(viewer);
        return self != null && self.aliveInRound() && viewer.getGameMode() != GameMode.SPECTATOR;
    }

    /** Beschworene Helfer sofort der Seite ihres Besitzers zuordnen, damit ihr Name bei Gegnern nie aufblitzt. */
    public void addSummon(Entity mob, Side side) {
        if (side == null) return;
        for (Scoreboard sb : boards.values()) {
            Team t = sb.getTeam(side.teamKey());
            if (t != null) t.addEntry(mob.getUniqueId().toString());
        }
    }

    private void updateTeams(Player viewer, Scoreboard sb) {
        boolean hide = hidesNames(viewer);
        ArenaPlayer self = match.player(viewer);
        boolean fighting = match.phase() == Phase.ANNOUNCE || match.phase() == Phase.COMBAT;
        for (Side side : match.sides()) {
            Team t = sb.getTeam(side.teamKey());
            if (t == null) {
                t = sb.registerNewTeam(side.teamKey());
                t.color(side.color().text);
                t.setAllowFriendlyFire(true);
                t.setCanSeeFriendlyInvisibles(true);
                if (side.isTeam()) t.prefix(Text.mm(side.color().tag() + "[" + side.color().german.charAt(0) + "] "));
            }
            for (ArenaPlayer ap : side.members()) {
                if (!t.hasEntry(ap.name())) t.addEntry(ap.name());
            }
            if (fighting) {
                for (String id : match.training().entityIds(side)) if (!t.hasEntry(id)) t.addEntry(id);
            } else {
                for (String entry : new ArrayList<>(t.getEntries())) if (entry.length() == 36) t.removeEntry(entry);   // Kreaturen der letzten Runde
            }
            Team.OptionStatus names = hide && self.side() != side ? Team.OptionStatus.NEVER : Team.OptionStatus.ALWAYS;
            if (t.getOption(Team.Option.NAME_TAG_VISIBILITY) != names) t.setOption(Team.Option.NAME_TAG_VISIBILITY, names);
        }
    }

    private void render(Player p, Scoreboard sb) {
        Objective obj = sb.getObjective("marena");
        if (obj == null) return;
        List<String> lines = lines(match.player(p));
        obj.displayName(title(p, lines.size()));
        for (int i = 0; i < MAX_LINES; i++) {
            String entry = "marena-line-" + i;
            if (i < lines.size()) {
                Score score = obj.getScore(entry);
                score.setScore(MAX_LINES - i);
                score.customName(Text.mm(lines.get(i)));
            } else {
                sb.resetScores(entry);
            }
        }
    }

    private static final net.kyori.adventure.text.Component PLAIN_TITLE =
            Text.mm("<gradient:#ff5f6d:#ffc371><bold>MUTATIONSARENA</bold></gradient>");

    /** Titelzeile; mit Resource Pack liegt darin ein dunkles Panel (feste Breite) hinter der ganzen Seitenleiste. */
    private net.kyori.adventure.text.Component title(Player p, int lineCount) {
        if (!Screen.pack(p)) return PLAIN_TITLE;
        var g = Screen.g();
        var panel = g.glyph("sb_panel_" + Math.max(3, Math.min(15, lineCount)));
        if (panel == null) return PLAIN_TITLE;
        int w = g.layoutInt("sb_width", 150);
        net.kyori.adventure.text.Component text = Text.mm("<gradient:#FFE7A0:#FFB13B><bold>MUTATIONSARENA</bold></gradient>");
        int tw = de.marc.arena.game.pack.VanillaWidth.of(text);
        int left = Math.max(0, (w - tw) / 2);
        return net.kyori.adventure.text.Component.text()
                .append(Screen.space(-2)).append(de.marc.arena.game.pack.PackItems.glyphs(panel.chars()))
                .append(Screen.space(-(panel.advance() - 2)))
                .append(Screen.space(left)).append(text).append(Screen.space(Math.max(0, w - tw - left)))
                .build();
    }

    /** Echtes Minecraft-Herz aus dem Pack (sonst Textherz). */
    private static String heart(Player p, String glyph) {
        if (p != null && de.marc.arena.game.ui.Screen.pack(p)) {
            var gl = de.marc.arena.game.ui.Screen.g().glyph(glyph);
            if (gl != null) return "<white><!shadow>" + gl.chars() + "</!shadow></white>";
        }
        return glyph.contains("empty") ? "<dark_gray>❤</dark_gray>" : "<red>❤</red>";
    }

    private List<String> lines(ArenaPlayer self) {
        List<String> l = new ArrayList<>();
        Phase phase = match.phase();
        if (match.isSandbox()) {
            l.add("<gray>Testmodus");
            l.add("");
            if (self != null) {
                l.add("<gray>Mutationen: <white>" + self.mutations().size());
                l.add("<gray>K/T: <white>" + self.kills() + "<gray>/<white>" + self.deaths());
            }
            l.add("");
            l.add("<dark_gray>/arena stop beendet");
            return l;
        }
        int[] rc = match.waitingForReady() ? match.readyCount() : null;
        String time = phase == Phase.WAITING ? "…" : rc != null ? "Bereit " + rc[0] + "/" + rc[1] : Text.time(match.phaseSecondsLeft());
        Player viewer = self != null ? self.player() : null;
        String heart = heart(viewer, "heart_full_s"), dead = heart(viewer, "heart_empty_s");
        l.add("<gray>Runde <white><bold>" + match.round() + "</bold> <yellow>" + time);
        l.add("<dark_gray>" + phase.displayName());
        if (match.arena() != null && (phase == Phase.ANNOUNCE || phase == Phase.COMBAT || phase == Phase.ROUND_END)) {
            l.add("<dark_gray>" + match.arena().displayName());
        }
        l.add(" ");
        for (Side s : match.sides()) {
            boolean own = self != null && self.side() == s;
            String name = s.plainName();
            if (name.startsWith("Team ")) name = name.substring(5);
            if (name.length() > 9) name = name.substring(0, 9);
            if (s.eliminated()) {
                l.add(dead + " <dark_gray><st>" + name + "</st>");
                continue;
            }
            String alive = "";
            if (phase == Phase.COMBAT && !s.isAi() && match.mode() == ArenaMode.DUO) {
                int a = 0;
                for (ArenaPlayer ap : s.members()) if (ap.aliveInRound()) a++;
                alive = " <dark_gray>" + a + "/" + s.members().size();
            }
            l.add(heart + " <white><bold>×" + Math.max(0, s.lives()) + "</bold> " + s.color().tag() + (own ? "<bold>" : "") + name
                    + (own ? "</bold>" : "") + alive);
        }
        l.add("  ");
        if (self != null) {
            if (self.side() != null && self.side().isTeam()) {
                for (ArenaPlayer o : self.side().members()) {
                    if (o == self) continue;
                    Player op = o.player();
                    String hp;
                    if (op == null) hp = "<dark_gray>offline";
                    else if (phase == Phase.COMBAT && !o.aliveInRound()) hp = "<dark_gray>✝";
                    else hp = "<red>❤<white>" + Text.num(op.getHealth() / 2);
                    String n = o.name().length() > 8 ? o.name().substring(0, 8) : o.name();
                    l.add("<light_purple>" + n + " " + hp);
                }
            }
            l.add("<gray>K/D <white>" + self.kills() + "<gray>/<white>" + self.deaths());
            l.add("<gray>Schaden <white>" + Math.round(self.damageDealt()));
            l.add("<gray>Gold <gold><bold>" + self.gold());
            l.add("<gray>Mutationen <light_purple>" + self.mutations().size());
        } else {
            l.add("<gray>Du schaust zu");
        }
        while (l.size() > MAX_LINES) l.remove(l.size() - 1);
        return l;
    }
}
