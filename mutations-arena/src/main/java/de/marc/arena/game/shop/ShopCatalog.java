package de.marc.arena.game.shop;

import de.marc.arena.api.StatType;
import de.marc.arena.game.Keys;
import de.marc.arena.game.match.Side;
import de.marc.arena.game.util.Items;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Alle Shop-Einträge mit Preisen. Preise können über config.yml (shop.preise.<id>) überschrieben werden. */
public final class ShopCatalog {

    // Ausrüstung
    public static final String SWORD = "schwert", AXE = "axt", MACE = "streitkolben", TRIDENT = "dreizack";
    public static final String BOW = "bogen", CROSSBOW = "armbrust", ROD = "angel";
    public static final String HELMET = "helm", CHEST = "brustpanzer", LEGS = "hose", BOOTS = "stiefel";
    // Verzauberungen
    public static final String SHARPNESS = "schaerfe", FIRE_ASPECT = "verbrennung", KNOCKBACK = "rueckstoss",
            PROTECTION = "schutz", FEATHER = "federfall", POWER = "staerke", PUNCH = "schlag", FLAME = "flamme",
            QUICK_CHARGE = "schnellladen", MULTISHOT = "mehrfachschuss", PIERCING = "durchschuss",
            DENSITY = "dichte", BREACH = "bresche", LOYALTY = "loyalitaet",
            WIND_BURST = "windstoss", PROJECTILE_PROT = "schusssicher", BLAST_PROT = "explosionsschutz",
            FIRE_PROT = "feuerschutz", THORNS = "stacheln", SHIELD_BASH = "schildstoss", SHIELD_SPIKES = "schilddornen";
    public static final String SHIELD = "schild";
    public static final String REROLL = "reroll-token";

    private static final String[] TIERS = {"Leder", "Kette", "Eisen", "Diamant", "Netherit"};

    private final Map<String, ShopItem> items = new LinkedHashMap<>();

    public ShopCatalog(Map<String, int[]> priceOverrides, int rerollPrice) {
        // ---------------- Waffen ----------------
        add(ShopItem.track(SWORD, Category.WEAPONS, "Schwert", "Schnelle, verlässliche Nahkampfwaffe. <white>1,6 Schläge/s</white> – warte den Schlag-Cooldown ab für vollen Schaden.",
                1, new String[]{"Holz", "Stein", "Eisen", "Diamant", "Netherit"},
                new Material[]{Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD},
                new int[]{150, 350, 650, 850}, null, null));
        add(ShopItem.track(AXE, Category.WEAPONS, "Axt", "Langsamer, aber <white>+2 Schaden</white> pro Schlag. Für harte Einzeltreffer und Krits aus dem Sprung.",
                0, new String[]{"Stein", "Eisen", "Diamant", "Netherit"},
                new Material[]{Material.STONE_AXE, Material.IRON_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE},
                new int[]{200, 420, 720, 900}, null, null));
        add(ShopItem.track(MACE, Category.WEAPONS, "Streitkolben", "Schaden steigt mit der Fallhöhe. Windkugeln bringen dich hoch, <white>Windstoß</white> nach jedem Treffer gleich wieder.",
                0, new String[]{"Streitkolben"}, new Material[]{Material.MACE}, new int[]{850}, null, null));
        add(ShopItem.track(TRIDENT, Category.WEAPONS, "Dreizack", "Nahkampf- und Wurfwaffe (8 Schaden geworfen). Muss nach dem Wurf aufgehoben werden – oder Loyalität.",
                0, new String[]{"Dreizack"}, new Material[]{Material.TRIDENT}, new int[]{650}, null, null));

        // ---------------- Fernkampf ----------------
        add(ShopItem.track(BOW, Category.RANGED, "Bogen", "Klassischer Fernkampf. Braucht Pfeile.",
                0, new String[]{"Bogen"}, new Material[]{Material.BOW}, new int[]{250}, null, null));
        add(ShopItem.track(CROSSBOW, Category.RANGED, "Armbrust", "Lädt langsam, trifft hart. Braucht Pfeile.",
                0, new String[]{"Armbrust"}, new Material[]{Material.CROSSBOW}, new int[]{300}, null, null));
        add(ShopItem.track(ROD, Category.RANGED, "Angel", "Der Klassiker: Gegner heranziehen und Kombos unterbrechen.",
                0, new String[]{"Angel"}, new Material[]{Material.FISHING_ROD}, new int[]{120}, null, null));
        add(arrows("pfeile", "Pfeile", "16 normale Pfeile.", Material.ARROW, 40, 16, 128, null));
        add(arrows("giftpfeile", "Giftpfeile", "6 Pfeile mit Vergiftung.", Material.TIPPED_ARROW, 120, 6, 32, PotionType.POISON));
        add(arrows("langsampfeile", "Langsamkeitspfeile", "6 Pfeile mit Langsamkeit.", Material.TIPPED_ARROW, 100, 6, 32, PotionType.SLOWNESS));
        add(arrows("spektralpfeile", "Spektralpfeile", "12 Pfeile, die Getroffene leuchten lassen.", Material.SPECTRAL_ARROW, 60, 12, 64, null));

        // ---------------- Rüstung ----------------
        add(armor(HELMET, "Helm", new Material[]{Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET, Material.DIAMOND_HELMET, Material.NETHERITE_HELMET},
                new int[]{60, 150, 300, 500, 650}));
        add(armor(CHEST, "Brustpanzer", new Material[]{Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE},
                new int[]{100, 250, 450, 750, 950}));
        add(armor(LEGS, "Hose", new Material[]{Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS, Material.DIAMOND_LEGGINGS, Material.NETHERITE_LEGGINGS},
                new int[]{90, 220, 400, 650, 850}));
        add(armor(BOOTS, "Stiefel", new Material[]{Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS, Material.DIAMOND_BOOTS, Material.NETHERITE_BOOTS},
                new int[]{60, 150, 300, 500, 650}));

        add(ShopItem.track(SHIELD, Category.ARMOR, "Schild", "Nebenhand, Rechtsklick zum Blocken. Fängt Treffer und Pfeile von vorn ab, bis seine <white>Haltbarkeit</white> leer ist – dann zerbricht er kurz. Äxte schlagen ihn sofort weg, der Streitkolben trifft ihn doppelt.",
                0, new String[]{"Holz (16)", "Eisen (24)", "Diamant (34)", "Netherit (46)"},
                new Material[]{Material.SHIELD}, new int[]{550, 350, 500, 700}, null, null));

        // ---------------- Verzauberungen ----------------
        ench(SHARPNESS, "Schärfe", "Mehr Schaden für Schwert, Axt und Dreizack.", 5, new int[]{200, 300, 400, 550, 700}, null, null);
        ench(FIRE_ASPECT, "Verbrennung", "Schwert und Axt setzen Gegner in Brand.", 2, new int[]{300, 450},
                null, null);
        ench(KNOCKBACK, "Rückstoß", "Das Schwert schleudert Gegner weg. Tödlich bei Abgründen.", 2, new int[]{150, 260}, null, null);
        ench(PROTECTION, "Schutz", "Weniger Schaden auf allen Rüstungsteilen.", 4, new int[]{250, 350, 500, 700},
                l -> l.has(HELMET) || l.has(CHEST) || l.has(LEGS) || l.has(BOOTS), "Benötigt ein Rüstungsteil");
        ench(FEATHER, "Federfall", "Weniger Fallschaden (Stiefel).", 4, new int[]{80, 120, 160, 220},
                l -> l.has(BOOTS), "Benötigt Stiefel");
        ench(POWER, "Stärke", "Mehr Pfeilschaden (Bogen).", 5, new int[]{300, 440, 600, 800, 1100}, l -> l.has(BOW), "Benötigt einen Bogen");
        ench(PUNCH, "Schlag", "Pfeile stoßen zurück (Bogen).", 2, new int[]{400, 700}, l -> l.has(BOW), "Benötigt einen Bogen");
        ench(FLAME, "Flamme", "Pfeile setzen in Brand (Bogen).", 1, new int[]{600}, l -> l.has(BOW), "Benötigt einen Bogen");
        ench(QUICK_CHARGE, "Schnellladen", "Armbrust lädt schneller.", 3, new int[]{150, 250, 350}, l -> l.has(CROSSBOW), "Benötigt eine Armbrust");
        ench(MULTISHOT, "Mehrfachschuss", "Armbrust feuert drei Pfeile.", 1, new int[]{400}, l -> l.has(CROSSBOW), "Benötigt eine Armbrust");
        ench(PIERCING, "Durchschuss", "Armbrust-Pfeile durchbohren Ziele.", 3, new int[]{120, 200, 300}, l -> l.has(CROSSBOW), "Benötigt eine Armbrust");
        ench(DENSITY, "Dichte", "Mehr Fallschaden-Bonus (Streitkolben).", 3, new int[]{130, 220, 320}, l -> l.has(MACE), "Benötigt einen Streitkolben");
        ench(BREACH, "Bresche", "Streitkolben ignoriert Rüstung teilweise.", 2, new int[]{220, 380}, l -> l.has(MACE), "Benötigt einen Streitkolben");
        ench(WIND_BURST, "Windstoß", "Ein Schmetterschlag aus dem Fall (ab 2 Blöcken) katapultiert dich wieder hoch – und du kannst gleich noch einmal zuschlagen.", 3, new int[]{200, 280, 380}, l -> l.has(MACE), "Benötigt einen Streitkolben");
        ench(PROJECTILE_PROT, "Schusssicher", "Je Stufe rund 8 % weniger Schaden durch Pfeile und andere Geschosse (Brustpanzer).", 4, new int[]{150, 220, 300, 400}, l -> l.has(CHEST), "Benötigt einen Brustpanzer");
        ench(BLAST_PROT, "Explosionsschutz", "Je Stufe rund 8 % weniger Explosionsschaden und weniger Rückstoß durch Explosionen (Hose).", 3, new int[]{100, 150, 210}, l -> l.has(LEGS), "Benötigt eine Hose");
        ench(FIRE_PROT, "Feuerschutz", "Je Stufe rund 8 % weniger Schaden durch Feuer und Lava, du brennst kürzer (Helm).", 3, new int[]{100, 150, 210}, l -> l.has(HELMET), "Benötigt einen Helm");
        ench(THORNS, "Stacheln", "Nahkämpfer bekommen manchmal Schaden zurück: 15 % Chance je Stufe (Brustpanzer).", 3, new int[]{160, 240, 340}, l -> l.has(CHEST), "Benötigt einen Brustpanzer");
        ench(SHIELD_BASH, "Schildstoß", "Geblockte Nahkämpfer werden zurückgestoßen (Schild).", 2, new int[]{180, 280}, l -> l.has(SHIELD), "Benötigt einen Schild");
        ench(SHIELD_SPIKES, "Schilddornen", "Je Stufe bekommt der Angreifer 15 % des geblockten Nahkampfschadens zurück (Schild).", 3, new int[]{180, 260, 360}, l -> l.has(SHIELD), "Benötigt einen Schild");
        ench(LOYALTY, "Loyalität", "Der Dreizack kehrt nach dem Wurf zurück.", 3, new int[]{150, 200, 250}, l -> l.has(TRIDENT), "Benötigt einen Dreizack");

        // ---------------- Verbrauchsgüter ----------------
        add(ShopItem.consumable("goldapfel", "Goldener Apfel", "Regeneration II und 2 Absorptionsherzen.", Material.GOLDEN_APPLE, 225, 1, 6, null, null,
                (n, c) -> tagged(Items.of(Material.GOLDEN_APPLE, n).build(), "goldapfel")));
        add(ShopItem.consumable("heiltrank", "Wurftrank der Heilung", "Heilt sofort 4 Herzen (auch Verbündete).", Material.SPLASH_POTION, 180, 1, 6, null, null,
                (n, c) -> potion(Material.SPLASH_POTION, PotionType.STRONG_HEALING, n, "heiltrank")));
        add(ShopItem.consumable("regentrank", "Trank der Regeneration", "Regeneration für 45 s.", Material.POTION, 230, 1, 3, null, null,
                (n, c) -> potion(Material.POTION, PotionType.REGENERATION, n, "regentrank")));
        add(ShopItem.consumable("staerketrank", "Trank der Stärke", "+3 Nahkampfschaden für 3 Minuten.", Material.POTION, 250, 1, 3, null, null,
                (n, c) -> potion(Material.POTION, PotionType.STRENGTH, n, "staerketrank")));
        add(ShopItem.consumable("tempotrank", "Trank der Schnelligkeit", "+20 % Tempo für 3 Minuten.", Material.POTION, 120, 1, 3, null, null,
                (n, c) -> potion(Material.POTION, PotionType.SWIFTNESS, n, "tempotrank")));
        add(ShopItem.consumable("enderperle", "Enderperle", "Teleportiere dich, wohin sie fällt.", Material.ENDER_PEARL, 175, 1, 4, null, null,
                (n, c) -> tagged(Items.of(Material.ENDER_PEARL, n).build(), "enderperle")));
        add(ShopItem.consumable("windkugeln", "Windkugeln", "4 Stück. Katapultieren dich und Gegner.", Material.WIND_CHARGE, 150, 4, 12, null, null,
                (n, c) -> tagged(Items.of(Material.WIND_CHARGE, n).build(), "windkugeln")));
        add(ShopItem.consumable("schneebaelle", "Schneebälle", "16 Stück. Kein Schaden, aber Rückstoß.", Material.SNOWBALL, 40, 16, 64, null, null,
                (n, c) -> tagged(Items.of(Material.SNOWBALL, n).build(), "schneebaelle")));
        add(ShopItem.consumable("spinnennetz", "Spinnennetz", "2 Stück. Fängt Verfolger.", Material.COBWEB, 80, 2, 8, null, null,
                (n, c) -> tagged(Items.of(Material.COBWEB, n).build(), "spinnennetz")));
        add(ShopItem.consumable("tnt", "TNT", "Zündet beim Platzieren (2 s). Zerstört keine Blöcke.", Material.TNT, 150, 1, 4, null, null,
                (n, c) -> tagged(Items.of(Material.TNT, n).build(), "tnt")));

        // ---------------- Talismane ----------------
        add(ShopItem.talisman("vampirzahn", "Vampirzahn", "Heilt dich um einen Teil deines Schadens.", Material.GHAST_TEAR, 480, StatType.LIFESTEAL, 0.08));
        add(ShopItem.talisman("eisenherz", "Eisenherz", "Mehr maximale Lebenspunkte.", Material.IRON_BLOCK, 400, StatType.MAX_HEALTH, 4));
        add(ShopItem.talisman("windfeder", "Windfeder", "Schneller laufen.", Material.FEATHER, 360, StatType.MOVE_SPEED, 0.10));
        add(ShopItem.talisman("klingenstein", "Klingenstein", "Mehr Schaden auf alles.", Material.QUARTZ, 520, StatType.DAMAGE, 0.08));
        add(ShopItem.talisman("schildkroetenpanzer", "Schildkrötenpanzer", "Weniger Schaden von allem.", Material.TURTLE_SCUTE, 480, StatType.DAMAGE_REDUCTION, 0.08));
        add(ShopItem.talisman("adlerauge", "Adlerauge", "Mehr Fernkampfschaden.", Material.ENDER_EYE, 400, StatType.PROJECTILE_DAMAGE, 0.15));
        add(ShopItem.talisman("kampfhandschuh", "Kampfhandschuh", "Mehr Nahkampfschaden.", Material.LEATHER, 400, StatType.MELEE_DAMAGE, 0.10));
        add(ShopItem.talisman("gluecksklee", "Glücksklee", "Höhere Chance auf kritische Treffer.", Material.LILY_PAD, 440, StatType.CRIT_CHANCE, 0.12));
        add(ShopItem.talisman("dornenranke", "Dornenranke", "Wirft Nahkampfschaden zurück.", Material.SWEET_BERRIES, 360, StatType.THORNS, 0.15));
        add(ShopItem.talisman("sanduhr", "Sanduhr", "Kürzere Abklingzeiten aktiver Mutationen.", Material.CLOCK, 440, StatType.COOLDOWN_REDUCTION, 0.15));
        add(ShopItem.talisman("goldmuenze", "Goldmünze", "Mehr Gold aus allen Einnahmen.", Material.SUNFLOWER, 450, StatType.GOLD_BONUS, 0.15));
        add(ShopItem.talisman("phoenixfeder", "Phönixfeder", "Regeneriert Leben im Kampf.", Material.BLAZE_POWDER, 440, StatType.REGENERATION, 0.25));
        add(ShopItem.talisman("schattenschleier", "Schattenschleier", "Chance, Treffern auszuweichen.", Material.PHANTOM_MEMBRANE, 480, StatType.DODGE_CHANCE, 0.07));
        add(ShopItem.talisman("felsenfaust", "Felsenfaust", "Mehr Rückstoß bei deinen Schlägen.", Material.COBBLESTONE, 320, StatType.ATTACK_KNOCKBACK, 0.4));
        add(ShopItem.talisman("ankerkette", "Ankerkette", "Weniger Rückstoß gegen dich.", Material.IRON_CHAIN, 320, StatType.KNOCKBACK_RESIST, 0.3));
        add(ShopItem.talisman("heilkristall", "Heilkristall", "Jede Heilung wirkt stärker.", Material.AMETHYST_SHARD, 380, StatType.HEALING_POWER, 0.25));

        // ---------------- Draft ----------------
        add(ShopItem.token(REROLL, "Reroll-Token", "Ziehe im Draft drei neue Karten. Wird automatisch verwendet, wenn der freie Reroll verbraucht ist.",
                Material.NETHER_STAR, rerollPrice, 5));

        for (Map.Entry<String, int[]> e : priceOverrides.entrySet()) {
            ShopItem item = items.get(e.getKey());
            if (item != null && e.getValue().length == item.prices.length) item.prices = e.getValue().clone();
        }
    }

    private void add(ShopItem item) { items.put(item.id(), item); }

    private void ench(String id, String name, String desc, int max, int[] prices, java.util.function.Predicate<Loadout> req, String reqText) {
        String[] names = new String[max];
        for (int i = 0; i < max; i++) names[i] = name + " " + roman(i + 1);
        add(ShopItem.track(id, Category.ENCHANTS, name, desc, 0, names, new Material[]{Material.ENCHANTED_BOOK}, prices, req, reqText));
    }

    private static ShopItem armor(String id, String name, Material[] icons, int[] prices) {
        String[] names = new String[TIERS.length];
        for (int i = 0; i < TIERS.length; i++) names[i] = TIERS[i];
        return ShopItem.track(id, Category.ARMOR, name, "Jede Stufe ersetzt die vorige. Leder in Teamfarbe.", 0, names, icons, prices, null, null);
    }

    private static ShopItem arrows(String id, String name, String desc, Material icon, int price, int bundle, int max, PotionType type) {
        ShopItem item = ShopItem.consumable(id, name, desc, icon, price, bundle, max, null, null, (n, c) -> {
            if (type == null) return tagged(Items.of(icon, n).build(), id);
            return potion(icon, type, n, id);
        });
        return item.withCategory(Category.RANGED);
    }

    static ItemStack tagged(ItemStack stack, String id) {
        var meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(Keys.CONSUMABLE, org.bukkit.persistence.PersistentDataType.STRING, id);
        stack.setItemMeta(meta);
        return stack;
    }

    private static ItemStack potion(Material material, PotionType type, int amount, String id) {
        ItemStack stack = Items.of(material, amount).meta(m -> {
            if (m instanceof PotionMeta pm) pm.setBasePotionType(type);
        }).build();
        return tagged(stack, id);
    }

    public static String roman(int n) {
        return switch (n) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

    public ShopItem get(String id) { return items.get(id); }

    public List<ShopItem> byCategory(Category category) {
        List<ShopItem> list = new ArrayList<>();
        for (ShopItem i : items.values()) if (i.category() == category) list.add(i);
        return list;
    }

    public List<ShopItem> all() { return Collections.unmodifiableList(new ArrayList<>(items.values())); }
}
