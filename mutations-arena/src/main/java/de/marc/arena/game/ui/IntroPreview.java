package de.marc.arena.game.ui;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaInstance;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.PlayerStates;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Admin-Vorschau: baut eine Special-Arena im freien Slot 4, spielt das Intro ab und lässt danach frei umsehen. */
public final class IntroPreview {
    private IntroPreview() {}

    private static boolean busy;

    public static void play(GameManager manager, Player p, ArenaInfo a) {
        Match m = manager.match();
        if (m != null && !m.isSandbox() && m.player(p) != null) { p.sendMessage(Text.msg("<red>Während eines Matches geht die Vorschau nicht. <gray>Linksklick legt die Arena für die nächste Runde fest.")); return; }
        if (busy) { p.sendMessage(Text.msg("<yellow>Es wird schon ein Intro vorbereitet.")); return; }
        busy = true;
        p.sendActionBar(Text.mm("<yellow>Baue <white>" + a.displayName() + " <yellow>auf …"));
        Location back = p.getLocation();
        try {
            manager.arenas().prepare(3, a, inst -> {
                busy = false;
                if (p.isOnline()) start(manager, p, a, inst, back);
            });
        } catch (Exception e) {
            busy = false;
            p.sendMessage(Text.msg("<red>Fehler beim Bauen: " + e.getMessage()));
        }
    }

    private static void start(GameManager manager, Player p, ArenaInfo a, ArenaInstance inst, Location back) {
        GameMode mode = p.getGameMode();
        ItemStack[] items = p.getInventory().getContents();
        PlayerStates.spectator(p);
        if (Screen.pack(p)) Screen.title(p, Screen.overlay("fs_black", null), Component.empty(), 0, 34, 6);
        inst.playIntro(List.of(p), () -> {
            if (!p.isOnline()) return;
            p.teleport(inst.spawns(0, 2, 1).get(0));
            p.setGameMode(mode == GameMode.SPECTATOR ? GameMode.ADVENTURE : mode);
            p.getInventory().setContents(items);
            if (inst instanceof de.marc.arena.arena.SlotInstance si) si.applyAmbience(p);
            p.sendMessage(Text.msg("<green>" + a.displayName() + " <gray>– schau dich um. Zurück: <yellow>/arena tp lobby"));
        });
    }
}
