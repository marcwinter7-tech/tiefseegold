package de.marc.arena.game.shop;

import de.marc.arena.game.GameConfig;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.util.Text;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Kauf- und Verkaufslogik des Shops. */
public final class ShopService {

    private final Match match;
    private final ShopCatalog catalog;
    private final GameConfig cfg;

    public ShopService(Match match, ShopCatalog catalog, GameConfig cfg) {
        this.match = match;
        this.catalog = catalog;
        this.cfg = cfg;
    }

    public ShopCatalog catalog() { return catalog; }

    /** Pack-Shop: Kauf/Verkauf ohne Vanilla-Klänge (das Menü spielt die eigenen Shop-Sounds). */
    private boolean quiet;

    public boolean buyQuiet(ArenaPlayer ap, Player player, ShopItem item) {
        quiet = true;
        try { return buy(ap, player, item); } finally { quiet = false; }
    }

    public boolean sellQuiet(ArenaPlayer ap, Player player, ShopItem item) {
        quiet = true;
        try { return sell(ap, player, item); } finally { quiet = false; }
    }

    public Match match() { return match; }

    public double sellFactor() { return cfg.sellFactor; }

    /** Darf der Spieler gerade einkaufen? Gibt eine Fehlermeldung oder null zurück. */
    public String denyReason(ArenaPlayer ap) {
        if (ap == null) return "Du spielst in keinem Match mit.";
        if (ap.side() == null || ap.side().eliminated()) return "Du bist ausgeschieden.";
        Phase p = match.phase();
        if (p != Phase.PREPARATION && p != Phase.WAITING) return "Der Shop ist nur in der Vorbereitung offen.";
        return null;
    }

    public int sellValue(ShopItem item, ArenaPlayer ap) {
        Loadout l = ap.loadout();
        return switch (item.kind()) {
            case TRACK -> l.level(item.id()) > item.minLevel() ? (int) Math.round(item.priceOfLevel(l.level(item.id())) * cfg.sellFactor) : 0;
            case CONSUMABLE -> {
                int count = l.consumable(item.id());
                if (count <= 0) yield 0;
                int units = Math.min(item.bundle(), count);
                yield (int) Math.round(item.priceForNext(0) * (units / (double) item.bundle()) * cfg.sellFactor);
            }
            case TALISMAN -> ap.talismans().contains(item.id()) ? (int) Math.round(item.priceForNext(0) * cfg.sellFactor) : 0;
            case TOKEN -> ap.rerollTokens() > 0 ? (int) Math.round(item.priceForNext(0) * cfg.sellFactor) : 0;
        };
    }

    /** Kauft eine Stufe/ein Bündel. true bei Erfolg. */
    public boolean buy(ArenaPlayer ap, Player player, ShopItem item) {
        String deny = denyReason(ap);
        if (deny != null) return fail(player, deny);
        Loadout l = ap.loadout();
        int price;
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                if (level >= item.maxLevel()) return fail(player, "Schon auf der höchsten Stufe.");
                if (!item.requirementMet(l)) return fail(player, item.requirementText());
                price = item.priceForNext(level);
                if (!pay(ap, player, price)) return false;
                l.setLevel(item.id(), level + 1);
                success(player, ap, item.name() + " <dark_gray>→ <white>" + item.levelName(level + 1), -price);
            }
            case CONSUMABLE -> {
                int count = l.consumable(item.id());
                if (count + item.bundle() > item.maxCount()) return fail(player, "Du kannst höchstens " + item.maxCount() + " davon tragen.");
                price = item.priceForNext(0);
                if (!pay(ap, player, price)) return false;
                l.addConsumable(item.id(), item.bundle());
                success(player, ap, item.name() + " <dark_gray>(<white>" + l.consumable(item.id()) + "</white>)", -price);
            }
            case TALISMAN -> {
                if (ap.talismans().contains(item.id())) return fail(player, "Diesen Talisman hast du schon.");
                if (ap.talismans().size() >= cfg.maxTalismans) return fail(player, "Höchstens " + cfg.maxTalismans + " Talismane – verkaufe zuerst einen (Rechtsklick).");
                price = item.priceForNext(0);
                if (!pay(ap, player, price)) return false;
                ap.talismans().add(item.id());
                ap.stats().add(source(item), item.stat(), item.statValue());
                match.context().refreshStats(player);
                success(player, ap, "Talisman " + item.name(), -price);
            }
            case TOKEN -> {
                if (ap.rerollTokens() >= item.maxCount()) return fail(player, "Du hast schon genug Tokens.");
                price = item.priceForNext(0);
                if (!pay(ap, player, price)) return false;
                ap.setRerollTokens(ap.rerollTokens() + 1);
                success(player, ap, "Reroll-Token <dark_gray>(<white>" + ap.rerollTokens() + "</white>)", -price);
            }
        }
        return true;
    }

    /** Verkauft eine Stufe/ein Bündel für den Verkaufsanteil. */
    public boolean sell(ArenaPlayer ap, Player player, ShopItem item) {
        String deny = denyReason(ap);
        if (deny != null) return fail(player, deny);
        Loadout l = ap.loadout();
        int value = sellValue(item, ap);
        switch (item.kind()) {
            case TRACK -> {
                int level = l.level(item.id());
                if (level <= item.minLevel()) return fail(player, "Nichts zum Verkaufen.");
                if (level == 1 && blocksSale(item.id(), l)) return fail(player, "Verkaufe zuerst die passenden Verzauberungen.");
                l.setLevel(item.id(), level - 1);
            }
            case CONSUMABLE -> {
                int count = l.consumable(item.id());
                if (count <= 0) return fail(player, "Nichts zum Verkaufen.");
                l.setConsumable(item.id(), count - Math.min(item.bundle(), count));
            }
            case TALISMAN -> {
                if (!ap.talismans().remove(item.id())) return fail(player, "Nichts zum Verkaufen.");
                ap.stats().removeSource(source(item));
                match.context().refreshStats(player);
            }
            case TOKEN -> {
                if (ap.rerollTokens() <= 0) return fail(player, "Nichts zum Verkaufen.");
                ap.setRerollTokens(ap.rerollTokens() - 1);
            }
        }
        ap.setGold(ap.gold() + value);
        if (!quiet) player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 0.7f);
        player.sendActionBar(Text.mm("<gray>Verkauft: <white>" + item.name() + " <gold>+" + value + " Gold <dark_gray>· <yellow>" + ap.gold() + " Gold"));
        return true;
    }

    public static String source(ShopItem item) { return "shop:talisman:" + item.id(); }

    private boolean blocksSale(String id, Loadout l) {
        return switch (id) {
            case ShopCatalog.BOW -> l.has(ShopCatalog.POWER) || l.has(ShopCatalog.PUNCH) || l.has(ShopCatalog.FLAME);
            case ShopCatalog.CROSSBOW -> l.has(ShopCatalog.QUICK_CHARGE) || l.has(ShopCatalog.MULTISHOT) || l.has(ShopCatalog.PIERCING);
            case ShopCatalog.MACE -> l.has(ShopCatalog.DENSITY) || l.has(ShopCatalog.BREACH) || l.has(ShopCatalog.WIND_BURST);
            case ShopCatalog.SHIELD -> l.has(ShopCatalog.SHIELD_BASH) || l.has(ShopCatalog.SHIELD_SPIKES);
            case ShopCatalog.TRIDENT -> l.has(ShopCatalog.LOYALTY);
            case ShopCatalog.BOOTS -> l.has(ShopCatalog.FEATHER) || lastArmor(id, l);
            case ShopCatalog.HELMET -> l.has(ShopCatalog.FIRE_PROT) || lastArmor(id, l);
            case ShopCatalog.CHEST -> l.has(ShopCatalog.PROJECTILE_PROT) || l.has(ShopCatalog.THORNS) || lastArmor(id, l);
            case ShopCatalog.LEGS -> l.has(ShopCatalog.BLAST_PROT) || lastArmor(id, l);
            default -> false;
        };
    }

    private static boolean lastArmor(String id, Loadout l) {
        if (!l.has(ShopCatalog.PROTECTION)) return false;
        int pieces = 0;
        for (String a : new String[]{ShopCatalog.HELMET, ShopCatalog.CHEST, ShopCatalog.LEGS, ShopCatalog.BOOTS}) if (l.has(a)) pieces++;
        return pieces <= 1;
    }

    private boolean pay(ArenaPlayer ap, Player player, int price) {
        if (price < 0) return fail(player, "Nicht verfügbar.");
        if (ap.gold() < price) return fail(player, "Zu wenig Gold – dir fehlen <gold>" + (price - ap.gold()) + " Gold<red>.");
        ap.setGold(ap.gold() - price);
        return true;
    }

    private void success(Player player, ArenaPlayer ap, String what, int delta) {
        if (!quiet) {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.6f);
        }
        player.sendActionBar(Text.mm("<green>Gekauft: <white>" + what + " <red>" + delta + " Gold <dark_gray>· <yellow>" + ap.gold() + " Gold"));
    }

    private boolean fail(Player player, String reason) {
        if (!quiet) player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
        player.sendActionBar(Text.mm("<red>" + reason));
        return false;
    }
}
