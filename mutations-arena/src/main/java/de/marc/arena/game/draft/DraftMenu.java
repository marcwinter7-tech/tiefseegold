package de.marc.arena.game.draft;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.ui.Menu;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Draft-Menü: drei große Karten (je 3x5 Felder, Rahmen in Seltenheitsfarbe). Jedes Feld einer Karte
 * zeigt beim Drüberfahren den vollen Kartentext; ein Klick wählt die Karte.
 * Unterste Zeile: Info, Reroll, eigene Mutationen, Karten des Partners (2v2).
 */
public final class DraftMenu extends Menu implements DraftView {

    private final ArenaPlayer ap;
    private final DraftService draft;
    private final Match match;

    public DraftMenu(Player viewer, ArenaPlayer ap, DraftService draft, Match match) {
        super(viewer, 6, Text.mm("<dark_gray>Draft " + (ap.draft() == null ? "" : ap.draft().number() + "/" + match.config().draftRounds.size()) + " <gray>· Wähle eine Karte"));
        this.ap = ap;
        this.draft = draft;
        this.match = match;
    }

    @Override
    public void render() {
        inventory.clear();
        DraftOffer offer = ap.draft();
        if (offer == null) return;
        List<Mutation> cards = offer.cards();
        for (int k = 0; k < 3; k++) {
            int col = k * 3;
            if (k >= cards.size()) {
                for (int row = 0; row < 5; row++) for (int c = 0; c < 3; c++)
                    inventory.setItem(row * 9 + col + c, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
                continue;
            }
            Mutation m = cards.get(k);
            Rarity r = m.rarity();
            String footer = "<green><bold>» Klicken zum Auswählen «";
            boolean glow = r.ordinal() >= Rarity.EPIC.ordinal();
            ItemStack frame = CardRenderer.item(m, r.frame(), footer, false);
            for (int row = 0; row < 5; row++) {
                for (int c = 0; c < 3; c++) {
                    inventory.setItem(row * 9 + col + c, frame);
                }
            }
            inventory.setItem(9 + col + 1, CardRenderer.item(m, m.icon(), footer, glow));
            inventory.setItem(18 + col + 1, CardRenderer.item(m, CardRenderer.rarityIcon(r), footer, glow));
            inventory.setItem(27 + col + 1, CardRenderer.item(m, CardRenderer.kindIcon(m), footer, false));
            // Stufe als Anzahl (1-6) am oberen Rand
            ItemStack top = CardRenderer.item(m, r.frame(), footer, false);
            top.setAmount(r.tier());
            inventory.setItem(col + 1, top);
        }

        for (int s = 45; s < 54; s++) inventory.setItem(s, Items.filler(Material.GRAY_STAINED_GLASS_PANE));
        inventory.setItem(45, Items.of(Material.CLOCK)
                .name("<yellow>Draft " + offer.number() + "/" + match.config().draftRounds.size())
                .lore(match.waitingForReady() ? "<gray>Die Runde startet, wenn alle bereit sind" : "<gray>Restzeit: <white>" + Text.time(match.phaseSecondsLeft()))
                .lore("<gray>Wer nicht wählt, bekommt eine zufällige Karte.")
                .build());
        boolean free = offer.freeRerolls() > 0;
        boolean can = free || ap.rerollTokens() > 0;
        inventory.setItem(47, Items.of(can ? Material.ENDER_EYE : Material.ENDER_PEARL)
                .name(can ? "<aqua><bold>Neu ziehen" : "<gray>Neu ziehen")
                .lore(free ? "<green>Freier Reroll verfügbar" : "<gray>Freier Reroll verbraucht")
                .lore("<gray>Reroll-Tokens: <white>" + ap.rerollTokens())
                .lore(can ? "<gray>Klicken: drei neue Karten" : "<red>Tokens gibt es im Shop (Draft-Reiter)")
                .glow(can).build());
        List<String> owned = new ArrayList<>();
        for (Mutation m : ap.mutations()) owned.add("<gray>• " + Text.color(m.rarity()) + m.name());
        Items book = Items.of(Material.BOOK).name("<white>Deine Mutationen <gray>(" + ap.mutations().size() + ")");
        if (owned.isEmpty()) book.lore("<dark_gray>Noch keine");
        for (String s : owned) book.lore(s);
        inventory.setItem(49, book.build());

        // Partner-Karten im 2v2
        ArenaPlayer partner = null;
        if (ap.side() != null && ap.side().isTeam()) {
            for (ArenaPlayer o : ap.side().members()) if (o != ap) { partner = o; break; }
        }
        if (partner != null && partner.draft() != null) {
            DraftOffer po = partner.draft();
            inventory.setItem(50, Items.of(Material.PLAYER_HEAD).skull(org.bukkit.Bukkit.getOfflinePlayer(partner.uuid()))
                    .name("<light_purple>Karten von " + partner.name())
                    .lore(po.chosen() ? "<green>Hat gewählt" : "<yellow>Wählt noch …")
                    .lore("<gray>Sprecht euch für Kombos ab!").build());
            for (int i = 0; i < po.cards().size() && i < 3; i++) {
                Mutation pm = po.cards().get(i);
                boolean picked = pm.id().equals(po.chosenId());
                inventory.setItem(51 + i, CardRenderer.item(pm, pm.icon(),
                        picked ? "<green>✔ Von " + partner.name() + " gewählt" : "<dark_gray>Karte von " + partner.name(), picked));
            }
        }
    }

    @Override
    public void refresh() { render(); }

    @Override
    public boolean onChosen(int index) { return false; }

    @Override
    public void click(int slot, ClickType type) {
        if (slot < 45) {
            int k = (slot % 9) / 3;
            draft.choose(ap, viewer, k);
            return;
        }
        if (slot == 47) {
            draft.reroll(ap, viewer);
            if (isOpen()) render();
        }
    }
}
