package de.marc.arena.game.ui;

import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Bout;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Bossbar pro Spieler: Phasen-Countdown, im Kampf der Feuerring-Status der eigenen Arena.
 * Blau ist im Pack unsichtbar und gehört der Event-Meldung ({@link EventScreens}).
 */
public final class BossBarView {

    private final Match match;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final java.util.Set<String> alarmed = new java.util.HashSet<>();

    public BossBarView(Match match) { this.match = match; }

    public void show(Player p) {
        BossBar bar = bars.computeIfAbsent(p.getUniqueId(),
                k -> BossBar.bossBar(Text.mm(""), 1f, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS));
        p.showBossBar(bar);
        update(p, bar);
    }

    public void hide(Player p) {
        BossBar bar = bars.remove(p.getUniqueId());
        if (bar != null) p.hideBossBar(bar);
    }

    public void update() {
        for (Map.Entry<UUID, BossBar> e : bars.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null) update(p, e.getValue());
        }
    }

    private void update(Player p, BossBar bar) {
        Phase phase = match.phase();
        String time = Text.time(match.phaseSecondsLeft());
        switch (phase) {
            case PREPARATION -> {
                String what = "<green>Vorbereitung <dark_gray>· <gray>Shop" + (match.draft().currentNumber() > 0 && match.config().draftNumber(match.round()) > 0 ? " & Draft" : "");
                if (match.waitingForReady()) {
                    int[] rc = match.readyCount();
                    set(bar, what + " <dark_gray>· <white>Bereit " + rc[0] + "/" + rc[1], rc[1] == 0 ? 0f : rc[0] / (float) rc[1], BossBar.Color.GREEN);
                } else set(bar, what + " <dark_gray>· <white>" + time, match.phaseProgress(), BossBar.Color.GREEN);
            }
            case WAITING -> set(bar, "<yellow>Arena wird aufgebaut …", 1f, BossBar.Color.YELLOW);
            case ANNOUNCE -> set(bar, "<light_purple>" + (match.arena() == null ? "Arena" : match.arena().displayName()) + " <dark_gray>· <white>gleich geht's los", match.phaseProgress(), BossBar.Color.PURPLE);
            case COMBAT -> combat(p, bar, time);
            case ROUND_END -> set(bar, "<aqua>Rundenende <dark_gray>· <gray>zurück in die Lobby", match.phaseProgress(), BossBar.Color.WHITE);
            case ENDED -> set(bar, "<gold>Match vorbei <dark_gray>· <gray>/stats für die Hall of Fame", match.phaseProgress(), BossBar.Color.YELLOW);
            case SANDBOX -> set(bar, "<white>Testmodus <dark_gray>· <gray>Mutationen frei ausprobieren", 1f, BossBar.Color.WHITE);
        }
    }

    /**
     * Feuerring-Leiste (HUD-DESIGN): nur der Feuerring nutzt die rote Bossbar – das Pack ersetzt deren Textur
     * durch die Flammen-Leiste. Countdown → Schrumpfen (mit Warnton) → Minimum.
     */
    private void combat(Player p, BossBar bar, String time) {
        ArenaPlayer ap = match.player(p);
        Bout bout = ap == null ? null : ap.bout();
        if (bout == null && !match.bouts().isEmpty()) bout = match.bouts().get(0);
        if (bout == null || bout.instance() == null) {
            set(bar, "<gold>Kampf <dark_gray>· <white>" + time, match.phaseProgress(), BossBar.Color.YELLOW);
            return;
        }
        if (bout.ended()) {
            set(bar, "<gray>Duell entschieden <dark_gray>· <white>warte auf die anderen", 1f, BossBar.Color.WHITE);
            return;
        }
        double r;
        try { r = bout.instance().ringRadius(); } catch (Exception e) { r = bout.initialRadius(); }
        double initial = bout.initialRadius(), RING_MIN = bout.instance().ringMin();
        boolean edge = bout.instance().arena() != null && bout.instance().arena().id().equals("ereignishorizont");   // hier bricht der Rand weg
        int start = match.config().ringStartSeconds, end = match.config().ringEndSeconds;
        int elapsed = match.combatTick() / 20;
        String prefix = ap != null && !ap.aliveInRound() ? "<gray>Zuschauer <dark_gray>· " : "";
        String flame = "🔥 ";
        var fg = de.marc.arena.game.pack.PackService.glyphs().glyph("boss_flame");
        if (fg != null && de.marc.arena.game.pack.PackService.active(p)) flame = "<white><shadow:#00000000>" + fg.chars() + "</shadow></white> ";
        if (r >= initial - 0.05 && elapsed < start + 1) {
            int secs = Math.max(0, start - elapsed);
            set(bar, prefix + flame + "<#FFB13B>" + (edge ? "Rand bricht weg in" : "Feuerring schließt sich in") + " <white><bold>" + secs + " s", secs / (float) Math.max(1, start), BossBar.Color.RED);
        } else if (r > RING_MIN + 0.05) {
            int secs = Math.max(0, end - elapsed);
            float progress = (float) Math.max(0, Math.min(1, (r - RING_MIN) / Math.max(0.1, initial - RING_MIN)));
            set(bar, prefix + flame + "<#FF6B3B><bold>" + (edge ? "DER RAND BRICHT WEG" : "FEUERRING SCHRUMPFT") + "</bold> <dark_gray>· <white>" + secs + " s", progress, BossBar.Color.RED);
            if (alarmed.add(bout.slot() + ":" + match.round() + ":" + p.getUniqueId())) {
                de.marc.arena.game.pack.PackService.sound(p, "hud.ring_alarm", 1f, 1f);
            }
        } else {
            set(bar, prefix + flame + "<#FF3B3B><bold>" + (edge ? "NUR DIE MITTE HÄLT NOCH" : "FEUERRING AM MINIMUM") + "</bold> <dark_gray>· <white>" + time, 0.02f, BossBar.Color.RED);
        }
    }

    private static void set(BossBar bar, String text, float progress, BossBar.Color color) {
        bar.name(Text.mm(text));
        bar.progress(Math.max(0f, Math.min(1f, progress)));
        bar.color(color);
    }
}
