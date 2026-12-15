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

/** Bossbar pro Spieler: Phasen-Countdown, im Kampf der Feuerring-Status der eigenen Arena. */
public final class BossBarView {

    private final Match match;
    private final Map<UUID, BossBar> bars = new HashMap<>();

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
            case PREPARATION -> set(bar, "<green>Vorbereitung <dark_gray>· <gray>Shop" + (match.draft().currentNumber() > 0 && match.config().draftNumber(match.round()) > 0 ? " & Draft" : "") + " <dark_gray>· <white>" + time,
                    match.phaseProgress(), BossBar.Color.GREEN);
            case WAITING -> set(bar, "<yellow>Arena wird aufgebaut …", 1f, BossBar.Color.YELLOW);
            case ANNOUNCE -> set(bar, "<light_purple>" + (match.arena() == null ? "Arena" : match.arena().displayName()) + " <dark_gray>· <white>gleich geht's los", match.phaseProgress(), BossBar.Color.PURPLE);
            case COMBAT -> combat(p, bar, time);
            case ROUND_END -> set(bar, "<aqua>Rundenende <dark_gray>· <gray>zurück in die Lobby", match.phaseProgress(), BossBar.Color.BLUE);
            case ENDED -> set(bar, "<gold>Match vorbei <dark_gray>· <gray>/stats für die Hall of Fame", match.phaseProgress(), BossBar.Color.YELLOW);
            case SANDBOX -> set(bar, "<white>Testmodus <dark_gray>· <gray>Mutationen frei ausprobieren", 1f, BossBar.Color.WHITE);
        }
    }

    private void combat(Player p, BossBar bar, String time) {
        ArenaPlayer ap = match.player(p);
        Bout bout = ap == null ? null : ap.bout();
        if (bout == null && !match.bouts().isEmpty()) bout = match.bouts().get(0);
        if (bout == null || bout.instance() == null) {
            set(bar, "<red>Kampf <dark_gray>· <white>" + time, match.phaseProgress(), BossBar.Color.RED);
            return;
        }
        if (bout.ended()) {
            set(bar, "<gray>Duell entschieden <dark_gray>· <white>warte auf die anderen", 1f, BossBar.Color.WHITE);
            return;
        }
        double r;
        try { r = bout.instance().ringRadius(); } catch (Exception e) { r = bout.initialRadius(); }
        double initial = bout.initialRadius();
        float progress = (float) Math.max(0, Math.min(1, r / initial));
        String prefix = ap != null && !ap.aliveInRound() ? "<gray>Zuschauer <dark_gray>· " : "";
        if (r < initial - 0.3) {
            set(bar, prefix + "<red>🔥 Feuerring schließt sich … <white>" + Math.round(r) + " Blöcke <dark_gray>· <white>" + time, progress, BossBar.Color.RED);
        } else {
            set(bar, prefix + "<gold>Kampf <dark_gray>· <gray>Feuerring ruht <dark_gray>· <white>" + time, match.phaseProgress(), BossBar.Color.YELLOW);
        }
    }

    private static void set(BossBar bar, String text, float progress, BossBar.Color color) {
        bar.name(Text.mm(text));
        bar.progress(Math.max(0f, Math.min(1f, progress)));
        bar.color(color);
    }
}
