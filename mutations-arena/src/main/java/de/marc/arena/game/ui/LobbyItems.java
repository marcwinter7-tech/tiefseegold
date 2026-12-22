package de.marc.arena.game.ui;

import de.marc.arena.game.Keys;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** Lobby-Hotbar: Shop, Draft, Bereit, Kosmetik, Statistik. (Mutationen: im Museum unter der Lobby.) */
public final class LobbyItems {

    public static final String SHOP = "shop", DRAFT = "draft", READY = "ready", STATS = "stats", COSMETICS = "cosmetics", MUTATIONS = "mutations", EXTRAS = "extras", PARKOUR = "parkour";
    public static final int PARKOUR_SLOT = 3;

    private LobbyItems() {}

    /** Hotbar während eines Matches in der Lobby. */
    public static void give(Player p, ArenaPlayer ap, Match match) {
        PlayerInventory inv = p.getInventory();
        inv.clear();
        boolean active = ap != null && ap.side() != null && !ap.side().eliminated();
        boolean prep = match.phase() == Phase.PREPARATION || match.phase() == Phase.WAITING;
        if (active && prep) {
            inv.setItem(0, Items.of(Material.EMERALD).name("<green><bold>Shop</bold> <gray>(Rechtsklick)")
                    .lore("<gray>Gold: <gold>" + ap.gold())
                    .lore("<gray>Waffen, Rüstung, Tränke, Talismane …").glow(true).tag(Keys.LOBBY_ITEM, SHOP).build());
            if (match.draft().pending(ap)) {
                inv.setItem(1, Items.of(Material.NETHER_STAR).name("<light_purple><bold>Draft</bold> <gray>(Rechtsklick)")
                        .lore("<yellow>Wähle eine neue Mutation!").glow(true).tag(Keys.LOBBY_ITEM, DRAFT).build());
            }
            if (match.phase() == Phase.PREPARATION) {
                inv.setItem(4, Items.of(ap.ready() ? Material.LIME_DYE : Material.GRAY_DYE)
                        .name(ap.ready() ? "<green><bold>Bereit ✔" : "<gray>Bereit? <dark_gray>(Rechtsklick)")
                        .lore("<gray>Sind alle bereit, startet die Runde sofort.")
                        .tag(Keys.LOBBY_ITEM, READY).build());
            }
        }
        if (ap != null) {
            inv.setItem(2, Items.of(Material.KNOWLEDGE_BOOK).name("<aqua><bold>Meine Mutationen</bold> <gray>(Rechtsklick)")
                    .lore("<gray>" + ap.mutations().size() + " Mutationen – darüberfahren zeigt, was sie tun")
                    .tag(Keys.LOBBY_ITEM, MUTATIONS).build());
        }
        inv.setItem(6, cosmetics());
        inv.setItem(7, extras());
        inv.setItem(8, stats());
        inv.setHeldItemSlot(active && prep ? 0 : 8);
    }

    /** Hotbar außerhalb eines Matches. */
    public static void giveIdle(Player p) {
        PlayerInventory inv = p.getInventory();
        inv.clear();
        inv.setItem(6, cosmetics());
        inv.setItem(7, extras());
        inv.setItem(8, stats());
    }

    /** Nur während eines Parkour-Laufs in der Hotbar. */
    static ItemStack parkour() {
        return Items.of(Material.RED_DYE).name("<red><bold>Parkour beenden</bold> <gray>(Rechtsklick)")
                .lore("<gray>Löst deine Kontrollpunkte auf und bringt dich zurück in die Lobby.").tag(Keys.LOBBY_ITEM, PARKOUR).build();
    }

    private static ItemStack extras() {
        return Items.of(Material.LEAD).name("<gold>Haustier & Musik <gray>(Rechtsklick)")
                .lore("<gray>Lobby-Haustier wählen und Lobby-Musik wechseln").tag(Keys.LOBBY_ITEM, EXTRAS).build();
    }

    private static ItemStack cosmetics() {
        return Items.of(Material.ARMOR_STAND).name("<light_purple>Kosmetik <gray>(Rechtsklick)")
                .lore("<gray>Kill-Effekte, Siegeseffekte, Spuren, Titel").tag(Keys.LOBBY_ITEM, COSMETICS).build();
    }

    private static ItemStack stats() {
        return Items.of(Material.WRITABLE_BOOK).name("<yellow>Statistik <gray>(Rechtsklick)")
                .lore("<gray>Match-Werte und Hall of Fame").tag(Keys.LOBBY_ITEM, STATS).build();
    }
}
