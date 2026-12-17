package de.marc.arena.game.cosmetic;

import de.marc.arena.game.stats.HallOfFame;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.ToLongFunction;

/** Alle Cosmetics mit ihren Freischalt-Bedingungen (aus der Statistik). */
public final class Cosmetics {

    private Cosmetics() {}

    public enum Category {
        KILL("Kill-Effekte", Material.DIAMOND_SWORD, "Erscheint, wenn du jemanden ausschaltest."),
        WIN("Siegeseffekte", Material.GOLDEN_HELMET, "Bei gewonnener Runde und auf dem Siegerpodest."),
        TRAIL("Spuren", Material.LEATHER_BOOTS, "Partikel hinter dir, wenn du läufst."),
        TITLE("Titel", Material.NAME_TAG, "Steht in der Lobby über deinem Kopf und in der Spielerliste.");

        public final String label;
        public final Material icon;
        public final String hint;

        Category(String label, Material icon, String hint) { this.label = label; this.icon = icon; this.hint = hint; }
    }

    /** Freischalt-Bedingung: Statistik-Wert ≥ Ziel. need = 0 → immer frei. */
    public record Requirement(String text, int need, ToLongFunction<Stat> value) {
        public long progress(Stat s) { return need <= 0 ? 0 : Math.min(need, value.applyAsLong(s)); }
        public boolean met(Stat s) { return need <= 0 || value.applyAsLong(s) >= need; }
    }

    /** Alle Werte eines Spielers, die Bedingungen brauchen. */
    public record Stat(long matches, long wins, long kills, long legendary, long mythic, long cursed, long secret) {
        public static Stat of(HallOfFame hof, UUID uuid) {
            HallOfFame.Entry e = hof.get(uuid);
            if (e == null) return new Stat(0, 0, 0, 0, 0, 0, 0);
            return new Stat(e.matches(), e.wins(), e.kills(), e.legendary(), e.mythic(),
                    hof.counter(uuid, "gezogen-verflucht"), hof.counter(uuid, "gezogen-secret"));
        }
    }

    public record Cosmetic(String id, Category cat, String name, String color, Material icon, String desc, Requirement req) {}

    private static Requirement free() { return new Requirement("Standard", 0, s -> 0); }
    private static Requirement kills(int n) { return new Requirement(n + " Kills", n, Stat::kills); }
    private static Requirement wins(int n) { return new Requirement(n + (n == 1 ? " Match gewonnen" : " Matches gewonnen"), n, Stat::wins); }
    private static Requirement matches(int n) { return new Requirement(n + (n == 1 ? " Match gespielt" : " Matches gespielt"), n, Stat::matches); }
    private static Requirement legendary(int n) { return new Requirement(n + (n == 1 ? " legendäre Karte gezogen" : " legendäre Karten gezogen"), n, Stat::legendary); }
    private static Requirement mythic(int n) { return new Requirement(n + (n == 1 ? " mythische Karte gezogen" : " mythische Karten gezogen"), n, Stat::mythic); }
    private static Requirement cursed() { return new Requirement("eine verfluchte Karte gezogen", 1, Stat::cursed); }
    private static Requirement secret() { return new Requirement("eine Secret-Karte gezogen", 1, Stat::secret); }

    public static final List<Cosmetic> ALL = new ArrayList<>();

    private static void add(String id, Category cat, String name, String color, Material icon, String desc, Requirement req) {
        ALL.add(new Cosmetic(id, cat, name, color, icon, desc, req));
    }

    static {
        // Kill-Effekte
        add("k_funken", Category.KILL, "Funkenregen", "#FFE14D", Material.FIREWORK_STAR, "Ein Funkenschauer über dem Besiegten.", free());
        add("k_herzen", Category.KILL, "Herzensbrecher", "#FF6B9A", Material.PINK_DYE, "Ein Ring aus Herzen platzt auf.", kills(10));
        add("k_gold", Category.KILL, "Goldregen", "#FFD15C", Material.GOLD_NUGGET, "Goldmünzen springen aus dem Gegner.", wins(3));
        add("k_seelen", Category.KILL, "Seelenfang", "#4DE8E8", Material.SOUL_LANTERN, "Die Seele steigt in einer Spirale auf.", kills(50));
        add("k_blitz", Category.KILL, "Donnerschlag", "#9FC8FF", Material.LIGHTNING_ROD, "Ein Blitz schlägt ein (nur Effekt).", kills(150));
        add("k_blutmond", Category.KILL, "Blutmond", "#FF3B6B", Material.RED_CANDLE, "Blutroter Wirbel und ein dumpfer Glockenschlag.", mythic(1));
        add("k_fluch", Category.KILL, "Fluchnebel", "#8BFF3A", Material.WITHER_ROSE, "Giftgrüner Nebel und flüsternde Seelen.", cursed());
        add("k_prisma", Category.KILL, "Prisma-Explosion", "#4DFFF3", Material.PRISMARINE_CRYSTALS, "Eine Regenbogen-Explosion.", secret());
        // Siegeseffekte
        add("w_feuerwerk", Category.WIN, "Feuerwerk", "#FFB13B", Material.FIREWORK_ROCKET, "Ein Feuerwerk über dir.", free());
        add("w_konfetti", Category.WIN, "Konfetti", "#FF9AD5", Material.CHERRY_LEAVES, "Bunter Konfettiregen.", wins(1));
        add("w_krone", Category.WIN, "Goldene Krone", "#FFD15C", Material.GOLDEN_HELMET, "Eine schwebende Krone aus Goldstaub.", wins(10));
        add("w_drache", Category.WIN, "Drachenatem", "#C58BFF", Material.DRAGON_BREATH, "Violetter Drachenatem steigt auf, dazu ein Brüllen.", wins(25));
        add("w_regenbogen", Category.WIN, "Regenbogen-Aura", "#4DFFF3", Material.HEART_OF_THE_SEA, "Ein Regenbogen-Wirbel um dich.", secret());
        // Spuren
        add("t_keine", Category.TRAIL, "Keine Spur", "#8E86A6", Material.BARRIER, "Ganz unauffällig.", free());
        add("t_noten", Category.TRAIL, "Notenspur", "#7CFF8A", Material.NOTE_BLOCK, "Bunte Noten hinter dir.", matches(5));
        add("t_kirsch", Category.TRAIL, "Kirschblüten", "#FFB7D5", Material.PINK_PETALS, "Rosa Blüten wehen hinter dir.", matches(15));
        add("t_flammen", Category.TRAIL, "Flammenspur", "#FF7A2A", Material.BLAZE_POWDER, "Kleine Flammen an deinen Füßen.", kills(50));
        add("t_gold", Category.TRAIL, "Goldstaub", "#FFD15C", Material.GLOWSTONE_DUST, "Glitzernder Goldstaub.", legendary(1));
        add("t_seelen", Category.TRAIL, "Seelenspur", "#4DE8E8", Material.SOUL_CAMPFIRE, "Seelenflammen folgen dir.", cursed());
        add("t_prisma", Category.TRAIL, "Prisma-Spur", "#4DFFF3", Material.AMETHYST_SHARD, "Regenbogen-Funken.", secret());
        // Titel
        add("ti_keiner", Category.TITLE, "Kein Titel", "#8E86A6", Material.PAPER, "", free());
        add("ti_neuling", Category.TITLE, "Neuling", "#C9CED6", Material.WOODEN_SWORD, "", matches(1));
        add("ti_kaempfer", Category.TITLE, "Kämpfer", "#5BD16B", Material.IRON_SWORD, "", kills(25));
        add("ti_champion", Category.TITLE, "Champion", "#4F8DFF", Material.DIAMOND_SWORD, "", wins(10));
        add("ti_sammler", Category.TITLE, "Sammler", "#FFB13B", Material.GOLDEN_APPLE, "", legendary(5));
        add("ti_mythos", Category.TITLE, "Mythenjäger", "#FF3B6B", Material.NETHER_STAR, "", mythic(3));
        add("ti_legende", Category.TITLE, "Legende", "#FFD15C", Material.NETHERITE_SWORD, "", wins(50));
        add("ti_verflucht", Category.TITLE, "Verfluchter", "#8BFF3A", Material.WITHER_SKELETON_SKULL, "", cursed());
        add("ti_secret", Category.TITLE, "Secret-Hüter", "#4DFFF3", Material.HEART_OF_THE_SEA, "", secret());
    }

    public static List<Cosmetic> of(Category cat) {
        List<Cosmetic> l = new ArrayList<>();
        for (Cosmetic c : ALL) if (c.cat() == cat) l.add(c);
        return l;
    }

    public static Cosmetic byId(String id) {
        for (Cosmetic c : ALL) if (c.id().equals(id)) return c;
        return null;
    }

    /** Standard der Kategorie (immer frei). */
    public static Cosmetic standard(Category cat) {
        for (Cosmetic c : ALL) if (c.cat() == cat && c.req().need() <= 0) return c;
        return null;
    }
}
