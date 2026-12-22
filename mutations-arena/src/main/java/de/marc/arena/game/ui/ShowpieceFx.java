package de.marc.arena.game.ui;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.mutation.core.Showpiece;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.function.IntFunction;

/** Bildschirm-Effekte der Sonderkarten: Entwicklung mitten im Match und Bluescreen beim Getroffenen. */
public final class ShowpieceFx implements Showpiece {

    private final GameManager manager;

    private ShowpieceFx(GameManager manager) { this.manager = manager; }

    public static void install(GameManager manager) { HOOK[0] = new ShowpieceFx(manager); }

    /**
     * Alte Stufe steht kurz da, dann wechseln weiße Silhouetten immer schneller zwischen alt und neu,
     * am Ende erscheint die neue Stufe vor drehenden Strahlen (zusammen 3 s).
     */
    @Override public void evolved(Player p, String cardId, int stage) {
        PackService.sound(p, "mut.evolve", 1f, 1f);
        if (!Screen.pack(p)) return;
        String base = "evo_" + cardId + "_";
        play(p, 60, t -> {
            if (t < 8) return base + (stage - 1) + "_a";
            if (t < 32) {
                double u = (t - 8) / 24.0;
                boolean next = Math.sin(u * u * 22) > 0 && u > 0.15;
                return base + (next ? stage : stage - 1) + "_w";
            }
            return base + stage + (t / 5 % 2 == 0 ? "_r" : "_s");
        });
    }

    @Override public void bluescreen(Player p, int ticks) {
        PackService.sound(p, "mut.bluescreen", 1f, 1f);
        if (!Screen.pack(p)) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, ticks + 10, 0, false, false));
            return;
        }
        // zwei ruhige Bilder mit kurzen Störungen dazwischen – kein schnelles Blinken
        play(p, ticks, t -> "fx_blue_" + (t % 20 >= 14 ? (t / 20 % 2 == 0 ? 1 : 3) : (t / 20 % 2 == 0 ? 0 : 2)));
    }

    private void play(Player p, int ticks, IntFunction<String> frame) {
        BukkitTask[] task = new BukkitTask[1];
        int[] t = {0};
        String[] last = {""};
        task[0] = manager.plugin().getServer().getScheduler().runTaskTimer(manager.plugin(), () -> {
            Match m = manager.match();
            if (t[0] >= ticks || !p.isOnline() || m == null || !m.isFighting(p)) {
                task[0].cancel();
                if (p.isOnline()) p.clearTitle();
                return;
            }
            String name = frame.apply(t[0]);
            if (!name.equals(last[0]) || t[0] % 15 == 0) Screen.title(p, Screen.glyph(name, null), Component.empty(), 0, 20, 4);
            last[0] = name;
            t[0]++;
        }, 0, 1);
    }
}
