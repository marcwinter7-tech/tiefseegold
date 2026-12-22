package de.marc.arena.game.ui;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.stats.HallOfFame;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Leuchtende Ranglistentafel in der Ruhmeshalle: Top 10, wechselt alle 8 Sekunden die Kategorie
 * (Siege, Kills, K/D, Schaden, Sternenpfad, Glückskind). Rechtsklick blättert weiter.
 */
public final class LeaderboardBoard implements Listener {

    private record Row(String name, double sort, String value) {}

    private static final String TAG = "mutationsarena_board";
    private static final String[] CATS = {"Siege", "Kills", "K/D", "Schaden", "Sternenpfad", "Glückskind"};

    private final GameManager manager;
    private final ParkourService parkour;
    /** Je Lobby eine Tafel (0 Sternwarte, 1 Drachenzitadelle). */
    private final TextDisplay[] displays = new TextDisplay[2];
    private final Interaction[] hitboxes = new Interaction[2];
    private BukkitTask task;
    private int cat, ticks;

    public LeaderboardBoard(GameManager manager, ParkourService parkour) {
        this.manager = manager;
        this.parkour = parkour;
    }

    public void start() {
        stop();
        for (int li = 0; li < 2; li++) spawnBoard(li);
        render();
        task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), () -> {
            if (++ticks >= 8) { ticks = 0; cat = (cat + 1) % CATS.length; render(); }
        }, 20L, 20L);
    }

    private void spawnBoard(int li) {
        List<Location> m = ((de.marc.arena.arena.ArenaManager) manager.arenas()).lobbyMarkers(li, "leaderboard");
        if (m.isEmpty()) return;
        Location at = m.get(0).clone();
        at.setYaw(-90f);   // Blick nach Osten (zur Halle)
        at.setPitch(0f);
        displays[li] = at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setBillboard(Display.Billboard.FIXED);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(org.bukkit.Color.fromARGB(225, 14, 9, 28));
            d.setLineWidth(220);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setTransformation(new Transformation(new Vector3f(0, 0.2f, 0), new Quaternionf(), new Vector3f(1.9f, 1.9f, 1.9f), new Quaternionf()));
        });
        hitboxes[li] = at.getWorld().spawn(at.clone().add(0.6, 0.4, 0), Interaction.class, i -> {
            i.setInteractionWidth(5.5f);
            i.setInteractionHeight(6f);
            i.setPersistent(false);
            i.addScoreboardTag(TAG);
        });
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        var w = manager.world();
        if (w != null) for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }

    @EventHandler
    public void onClick(PlayerInteractEntityEvent e) {
        if (!e.getRightClicked().equals(hitboxes[0]) && !e.getRightClicked().equals(hitboxes[1])) return;
        e.setCancelled(true);
        ticks = 0;
        cat = (cat + 1) % CATS.length;
        render();
        e.getPlayer().playSound(e.getPlayer().getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 0.6f, 1.4f);
    }

    /** Neu zeichnen (z. B. nach einem Matchende). */
    public void render() { for (int li = 0; li < 2; li++) render(li); }

    private void render(int li) {
        TextDisplay display = displays[li];
        if (display == null || !display.isValid()) return;
        StringBuilder sb = new StringBuilder();
        sb.append("<gradient:#FFE14D:#FF9E2C><bold>♛ RUHMESHALLE ♛</bold></gradient>\n");
        sb.append("<#4DFFF3><bold>‹ ").append(li == 1 && CATS[cat].equals("Sternenpfad") ? "Drachenspirale" : CATS[cat]).append(" ›</bold></#4DFFF3>\n");
        for (int i = 0; i < CATS.length; i++) sb.append(i == cat ? "<#4DFFF3>●</#4DFFF3>" : "<#3A3150>●</#3A3150>").append(i < CATS.length - 1 ? " " : "");
        sb.append("\n<#3A3150>━━━━━━━━━━━━━━━━━━</#3A3150>\n");
        List<Row> rows = rows(CATS[cat], li);
        String[] medal = {"<#FFD700>", "<#D9E4EF>", "<#E39A5B>"};
        for (int i = 0; i < 10; i++) {
            if (i < rows.size()) {
                Row r = rows.get(i);
                String c = i < 3 ? medal[i] : "<#A99FC4>";
                sb.append(c).append(i < 3 ? "<bold>" : "").append("#").append(i + 1).append("  ").append(Text.escape(r.name()))
                        .append(i < 3 ? "</bold>" : "").append("  <#3A3150>—</#3A3150>  <#FFD36B>").append(r.value()).append("</#FFD36B>");
            } else {
                sb.append("<#3A3150>#").append(i + 1).append("  –</#3A3150>");
            }
            sb.append("\n");
        }
        sb.append("<#6B5F86>Rechtsklick: weiter</#6B5F86>");
        display.text(Text.mm(sb.toString()));
    }

    private List<Row> rows(String category, int li) {
        List<Row> out = new ArrayList<>();
        HallOfFame hof = manager.hallOfFame();
        List<HallOfFame.Entry> all = hof.all();
        Function<HallOfFame.Entry, Row> f = switch (category) {
            case "Siege" -> e -> new Row(e.name(), e.wins(), String.valueOf(e.wins()));
            case "Kills" -> e -> new Row(e.name(), e.kills(), String.valueOf(e.kills()));
            case "K/D" -> e -> e.matches() < 3 ? null : new Row(e.name(), e.kd(), Text.num(e.kd()));
            case "Schaden" -> e -> new Row(e.name(), e.damage(), String.format(java.util.Locale.GERMANY, "%,d", e.damage()));
            case "Glückskind" -> e -> {
                long n = e.mythic() + hof.counter(e.uuid(), "gezogen-verflucht") + hof.counter(e.uuid(), "gezogen-secret");
                return n <= 0 ? null : new Row(e.name(), n, n + " ✦");
            };
            default -> null;
        };
        if (f != null) {
            for (HallOfFame.Entry e : all) {
                Row r = f.apply(e);
                if (r != null && r.sort() > 0) out.add(r);
            }
            out.sort(Comparator.comparingDouble(Row::sort).reversed());
        } else if (parkour != null) {
            for (Map.Entry<UUID, Long> e : parkour.bestTimes(li).entrySet()) {
                OfflinePlayer op = Bukkit.getOfflinePlayer(e.getKey());
                String name = op.getName() != null ? op.getName() : nameFromStats(e.getKey());
                out.add(new Row(name, e.getValue(), time(e.getValue())));
            }
            out.sort(Comparator.comparingDouble(Row::sort));
        }
        return out;
    }

    private String nameFromStats(UUID id) {
        HallOfFame.Entry e = manager.hallOfFame().get(id);
        return e == null ? "?" : e.name();
    }

    private static String time(long ms) {
        long m = ms / 60000, s = ms / 1000 % 60, d = ms / 100 % 10;
        return (m > 0 ? m + ":" + (s < 10 ? "0" : "") : "") + s + "," + d + " s";
    }
}
