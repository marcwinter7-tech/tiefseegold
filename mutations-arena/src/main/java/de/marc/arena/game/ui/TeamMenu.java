package de.marc.arena.game.ui;

import de.marc.arena.api.ArenaMode;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.Side;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Team-Einteilung für 2v2 vor dem Start. Linksklick = Rot, Rechtsklick = Blau, Shift = zufällig. */
public final class TeamMenu extends Menu {

    private final GameManager manager;
    private final List<UUID> shown = new ArrayList<>();

    public TeamMenu(Player viewer, GameManager manager) {
        super(viewer, 4, Text.mm("<dark_gray>Teams für 2v2"));
        this.manager = manager;
    }

    @Override
    public void render() {
        inventory.clear();
        shown.clear();
        Map<UUID, Integer> sel = manager.teamSelection();
        int slot = 10;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (slot > 16) break;
            Integer team = sel.get(p.getUniqueId());
            Side.Color c = team == null ? Side.Color.GRAY : (team == 0 ? Side.Color.RED : Side.Color.BLUE);
            inventory.setItem(slot, Items.of(Material.PLAYER_HEAD).skull(p)
                    .name(c.tag() + p.getName())
                    .lore("<gray>Team: " + c.tag() + (team == null ? "zufällig" : c.german))
                    .blank()
                    .lore("<white>Linksklick <gray>– Team Rot")
                    .lore("<white>Rechtsklick <gray>– Team Blau")
                    .lore("<white>Shift-Klick <gray>– zufällig").build());
            inventory.setItem(slot + 9, Items.filler(c.pane));
            shown.add(p.getUniqueId());
            slot++;
        }
        inventory.setItem(30, Items.of(Material.HOPPER).name("<yellow>Zufällig mischen").build());
        inventory.setItem(31, Items.of(Material.BARRIER).name("<red>Schließen").build());
        inventory.setItem(32, Items.of(Material.LIME_CONCRETE).name("<green><bold>2v2 starten").build());
    }

    @Override
    public void click(int slot, ClickType type) {
        Map<UUID, Integer> sel = manager.teamSelection();
        if (slot >= 10 && slot <= 16) {
            int i = slot - 10;
            if (i >= shown.size()) return;
            UUID id = shown.get(i);
            if (type.isShiftClick()) sel.remove(id);
            else sel.put(id, type.isRightClick() ? 1 : 0);
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.3f);
            render();
        } else if (slot == 30) {
            sel.clear();
            List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
            java.util.Collections.shuffle(online);
            for (int i = 0; i < online.size(); i++) sel.put(online.get(i).getUniqueId(), i % 2);
            render();
        } else if (slot == 31) {
            viewer.closeInventory();
        } else if (slot == 32) {
            viewer.closeInventory();
            manager.startMatch(viewer, ArenaMode.DUO);
        }
    }
}
