package de.marc.arena.game.ui;

import de.marc.arena.api.Mutation;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.stats.HallOfFame;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;

/** Statistik: aktuelles Match (oben) und Hall of Fame (unten). */
public final class StatsMenu extends Menu {

    private final GameManager manager;

    public StatsMenu(Player viewer, GameManager manager) {
        super(viewer, 6, Text.mm("<dark_gray>Statistik & Hall of Fame"));
        this.manager = manager;
    }

    @Override
    public void render() {
        inventory.clear();
        for (int s = 0; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        Match match = manager.match();
        inventory.setItem(4, Items.of(Material.CLOCK).name("<yellow><bold>Aktuelles Match")
                .lore(match == null || match.isSandbox() ? "<gray>Kein Match läuft." : "<gray>Runde " + match.round() + " · " + match.mode().displayName()).build());
        if (match != null && !match.isSandbox()) {
            int slot = 10;
            for (ArenaPlayer ap : match.players()) {
                if (slot > 16) break;
                Items b = Items.of(Material.PLAYER_HEAD).skull(Bukkit.getOfflinePlayer(ap.uuid()))
                        .name(ap.side().color().tag() + "<bold>" + ap.name())
                        .lore("<gray>Seite: " + ap.side().displayName() + " <white>" + ap.side().lives() + "<red>❤")
                        .lore("<gray>Kills/Tode/Assists: <white>" + ap.kills() + "/" + ap.deaths() + "/" + ap.assists())
                        .lore("<gray>Schaden: <white>" + Math.round(ap.damageDealt()))
                        .lore("<gray>Gold verdient: <gold>" + ap.goldEarned())
                        .blank().lore("<white>Mutationen:");
                if (ap.mutations().isEmpty()) b.lore("<dark_gray>keine");
                for (Mutation m : ap.mutations()) b.lore("<gray>• " + Text.color(m.rarity()) + m.name());
                inventory.setItem(slot++, b.build());
            }
        }
        inventory.setItem(22, Items.of(Material.GOLDEN_HELMET).name("<gold><bold>Hall of Fame").lore("<gray>Sortiert nach Siegen").hideAll().build());
        List<HallOfFame.Entry> top = manager.hallOfFame().top(14);
        int[] slots = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
        for (int i = 0; i < top.size() && i < slots.length; i++) {
            HallOfFame.Entry e = top.get(i);
            String medal = i == 0 ? "<gold>#1 " : i == 1 ? "<white>#2 " : i == 2 ? "<#cd7f32>#3 " : "<gray>#" + (i + 1) + " ";
            inventory.setItem(slots[i], Items.of(Material.PLAYER_HEAD).skull(Bukkit.getOfflinePlayer(e.uuid()))
                    .name(medal + "<white>" + e.name())
                    .lore("<gray>Siege: <gold>" + e.wins() + " <gray>/ " + e.matches() + " Matches")
                    .lore("<gray>Kills: <white>" + e.kills() + " <gray>· K/D: <white>" + Text.num(e.kd()))
                    .lore("<gray>Assists: <white>" + e.assists())
                    .lore("<gray>Schaden: <white>" + e.damage())
                    .lore("<gray>Gold: <gold>" + e.gold())
                    .lore("<gray>Beste Kills in einem Match: <white>" + e.bestKills())
                    .lore("<gray>Legendär/Mythisch gezogen: <gold>" + e.legendary() + "<gray>/<#ff2d55>" + e.mythic())
                    .build());
        }
        inventory.setItem(49, Items.of(Material.BARRIER).name("<red>Schließen").build());
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot == 49) viewer.closeInventory();
    }
}
