package de.marc.arena.game.ui;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;

/** Arena-Wahl: zwei Vorschläge, der Verlierer der letzten Runde klickt einen an. */
public final class ArenaVoteMenu extends Menu {

    private static final int[] SLOTS = {11, 15};
    private final Match match;

    public ArenaVoteMenu(Player viewer, Match match) {
        super(viewer, 3, Text.mm("<dark_gray>Nächste Arena wählen"));
        this.match = match;
    }

    @Override
    public void render() {
        inventory.clear();
        for (int s = 0; s < 27; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        List<ArenaInfo> opts = match.voteOptions();
        for (int i = 0; i < opts.size() && i < SLOTS.length; i++) {
            ArenaInfo a = opts.get(i);
            inventory.setItem(SLOTS[i], Items.of(a.icon() == null ? Material.MAP : a.icon())
                    .name("<gold><bold>" + a.displayName())
                    .lore("<gray>" + a.description())
                    .blank().lore("<yellow>Klick: diese Arena wählen").hideAll().build());
        }
        inventory.setItem(13, Items.of(Material.CLOCK).name("<white>Noch <gold>" + match.voteSecondsLeft() + " s")
                .lore("<gray>Danach entscheidet der Zufall.").build());
        inventory.setItem(22, Items.of(Material.ENDER_EYE).name("<light_purple>Zufall").lore("<gray>Lass das Schicksal entscheiden.").build());
    }

    @Override
    public void click(int slot, ClickType type) {
        ArenaPlayer ap = match.player(viewer);
        if (!match.canVote(ap)) { viewer.closeInventory(); return; }
        if (slot == 22) { match.resolveVote(ap, -1); return; }
        for (int i = 0; i < SLOTS.length; i++) if (SLOTS[i] == slot) { match.resolveVote(ap, i); return; }
    }
}
