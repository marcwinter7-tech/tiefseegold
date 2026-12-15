package de.marc.arena.mutation.cards;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.StatType;
import de.marc.arena.mutation.core.ActiveMutation;
import de.marc.arena.mutation.core.ArenaMutation;
import de.marc.arena.mutation.core.Checks;
import de.marc.arena.mutation.core.Fx;
import de.marc.arena.mutation.core.Missile;
import de.marc.arena.mutation.core.Motion;
import de.marc.arena.mutation.core.StatMutation;
import de.marc.arena.mutation.core.Targeting;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static de.marc.arena.api.Rarity.COMMON;

/** Gewöhnlich: kleine, solide Effekte mit einfachen Auslösern. */
public final class CommonCards {

    private CommonCards() {}

    public static void register(MutationRegistry r) {
        r.register(Wetzstein::new);
        r.register(Federfall::new);
        r.register(Adrenalin::new);
        r.register(Erstschlag::new);
        r.register(Sturzflug::new);
        r.register(() -> new StatMutation("dicke-haut", "Dicke Haut", COMMON, Material.LEATHER,
                "<gray>+2 Max. Leben und +4 % Schadensreduktion.", "verteidigung")
                .with(StatType.MAX_HEALTH, 2).with(StatType.DAMAGE_REDUCTION, 0.04));
        r.register(Hasenpfote::new);
        r.register(Adlerauge::new);
        r.register(Igel::new);
        r.register(Blutegel::new);
        r.register(Kampfrausch::new);
        r.register(ZweiterAtem::new);
        r.register(Goldader::new);
        r.register(Sparschwein::new);
        r.register(Kopfgeldjaeger::new);
        r.register(Holzfaeller::new);
        r.register(Fechtmeister::new);
        r.register(() -> new StatMutation("windhauch", "Windhauch", COMMON, Material.STRING,
                "<gray>+5 % Ausweichen und +5 % Tempo.", "verteidigung", "bewegung")
                .with(StatType.DODGE_CHANCE, 0.05).with(StatType.MOVE_SPEED, 0.05));
        r.register(Verwurzelt::new);
        r.register(Feuerfest::new);
        r.register(Rammbock::new);
        r.register(() -> new StatMutation("gluecks-pilz", "Glückspilz", COMMON, Material.RED_MUSHROOM,
                "<gray>+6 % Krit-Chance und +4 % Ausweichen.", "kampf", "verteidigung")
                .with(StatType.CRIT_CHANCE, 0.06).with(StatType.DODGE_CHANCE, 0.04));
        r.register(() -> new StatMutation("heil-kraeuter", "Heilkräuter", COMMON, Material.SWEET_BERRIES,
                "<gray>+15 % Heilkraft und 0,1 Leben pro Sekunde Regeneration.", "heilung")
                .with(StatType.HEALING_POWER, 0.15).with(StatType.REGENERATION, 0.1));
        r.register(Vorratskoecher::new);
        r.register(Sanitaetstasche::new);
        r.register(Rachsucht::new);
        r.register(Fliegenklatsche::new);
        r.register(Kaltbluetig::new);
        r.register(Gnadenstoss::new);
        r.register(Wachsam::new);
        r.register(Panzerplatte::new);
        r.register(Bestienschreck::new);
        // aktiv
        r.register(Ansturm::new);
        r.register(Verschnaufpause::new);
        r.register(Rauchbombe::new);
        r.register(Kampfschrei::new);
        r.register(Windstoss::new);
        r.register(Schneegestoeber::new);
    }

    // =====================================================================================
    // Passiv
    // =====================================================================================

    static final class Wetzstein extends ArenaMutation {
        private int hits;
        Wetzstein() {
            super("wetzstein", "Wetzstein", COMMON, Material.FLINT,
                    "<gray>Jeder <yellow>3.</yellow> Nahkampftreffer verursacht <red>+2</red> Schaden.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (!info.isMelee()) return;
            if (++hits % 3 == 0) {
                info.addDamage(2);
                Fx.particle(Fx.center(info.victim()), Particle.CRIT, 12, 0.3, 0.2);
                Fx.sound(info.victim().getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.6f, 1.6f);
            }
        }
    }

    static final class Federfall extends ArenaMutation {
        Federfall() {
            super("federfall", "Federfall", COMMON, Material.FEATHER,
                    "<gray>+8 % Tempo. Du erleidest <green>50 %</green> weniger Fallschaden.", "bewegung");
        }
        @Override public void onAcquire() { stat(StatType.MOVE_SPEED, 0.08); refresh(); }
        @Override public void onRoundStart() {
            tempAttribute(owner, Attribute.FALL_DAMAGE_MULTIPLIER, -0.5, AttributeModifier.Operation.ADD_SCALAR, 0);
        }
    }

    static final class Adrenalin extends ArenaMutation {
        Adrenalin() {
            super("adrenalin", "Adrenalin", COMMON, Material.SUGAR,
                    "<gray>Unter <red>40 %</red> Leben: +15 % Tempo und +10 % Schaden.", "kampf", "bewegung");
        }
        @Override public void onTick(int tick) {
            if (toggle("low", healthPct() < 0.4, StatType.MOVE_SPEED, 0.15, StatType.DAMAGE, 0.10) && isToggled("low")) {
                Fx.sound(loc(), Sound.ENTITY_PLAYER_BREATH, 1f, 1.4f);
                bar("<red>Adrenalin!");
            }
            if (isToggled("low") && tick % 10 == 0) Fx.dust(Fx.center(owner), Color.RED, 0.8f, 3, 0.3);
        }
    }

    static final class Erstschlag extends ArenaMutation {
        private final Set<UUID> hit = new HashSet<>();
        Erstschlag() {
            super("erstschlag", "Erstschlag", COMMON, Material.WOODEN_SWORD,
                    "<gray>Dein <yellow>erster</yellow> Treffer gegen jeden Gegner pro Runde verursacht <red>+3</red> Schaden.", "kampf");
        }
        @Override public void onRoundStart() { hit.clear(); }
        @Override public void onAttack(DamageInfo info) {
            LivingEntity v = info.victim();
            if (info.isSummon() || !ctx.isEnemyTarget(owner, v) || !hit.add(v.getUniqueId())) return;
            info.addDamage(3);
            Fx.particle(Fx.center(v), Particle.ENCHANTED_HIT, 20, 0.3, 0.3);
            Fx.sound(v.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 1f, 0.8f);
        }
    }

    static final class Sturzflug extends ArenaMutation {
        Sturzflug() {
            super("sturzflug", "Sturzflug", COMMON, Material.PHANTOM_MEMBRANE,
                    "<gray>Nahkampftreffer, während du fällst, verursachen <red>+1,5</red> Schaden.", "kampf", "bewegung");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && Checks.falling(owner)) {
                info.addDamage(1.5);
                Fx.particle(Fx.center(info.victim()), Particle.SWEEP_ATTACK, 1, 0, 0);
            }
        }
    }

    static final class Hasenpfote extends ArenaMutation {
        Hasenpfote() {
            super("hasenpfote", "Hasenpfote", COMMON, Material.RABBIT_FOOT,
                    "<gray>+6 % Tempo. Nach einem Kill oder Assist <aqua>4 s Tempo II</aqua>.", "bewegung");
        }
        @Override public void onAcquire() { stat(StatType.MOVE_SPEED, 0.06); refresh(); }
        @Override public void onKill(Player victim) { rush(); }
        @Override public void onAssist(Player victim) { rush(); }
        private void rush() {
            Fx.potion(owner, PotionEffectType.SPEED, 80, 1);
            Fx.particle(loc(), Particle.CLOUD, 10, 0.3, 0.05);
        }
    }

    static final class Adlerauge extends ArenaMutation {
        Adlerauge() {
            super("adlerauge", "Adlerauge", COMMON, Material.SPYGLASS,
                    "<gray>+8 % Fernkampfschaden. Treffer aus über <yellow>15 Blöcken</yellow> verursachen <red>+1,5</red> Schaden.", "fernkampf");
        }
        @Override public void onAcquire() { stat(StatType.PROJECTILE_DAMAGE, 0.08); }
        @Override public void onAttack(DamageInfo info) {
            if (info.isProjectile() && owner.getLocation().distanceSquared(info.victim().getLocation()) > 15 * 15) {
                info.addDamage(1.5);
                Fx.sound(owner.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.8f);
            }
        }
    }

    static final class Igel extends ArenaMutation {
        Igel() {
            super("igel", "Igel", COMMON, Material.CACTUS,
                    "<gray>8 % Dornen. Während du schleichst: <red>25 %</red> Dornen.", "verteidigung");
        }
        @Override public void onAcquire() { stat(StatType.THORNS, 0.08); }
        @Override public void onSneak(boolean sneaking) { toggle("sneak", sneaking, StatType.THORNS, 0.17); }
        @Override public void onTick(int tick) {
            if (!owner.isSneaking()) toggle("sneak", false, StatType.THORNS, 0.17);
            else if (tick % 10 == 0) Fx.blockDust(loc().add(0, 1, 0), Material.CACTUS, 4, 0.4);
        }
    }

    static final class Blutegel extends ArenaMutation {
        Blutegel() {
            super("blutegel", "Blutegel", COMMON, Material.FERMENTED_SPIDER_EYE,
                    "<gray>Nahkampftreffer heilen dich um <green>0,75</green> Leben, wenn das Ziel mehr Leben hat als du.", "heilung", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && info.victim().getHealth() > owner.getHealth()) {
                if (heal(0.75) > 0) Fx.particle(loc().add(0, 1.8, 0), Particle.HEART, 1, 0.2, 0);
            }
        }
    }

    static final class Kampfrausch extends ArenaMutation {
        private int stacks;
        private long lastHit;
        Kampfrausch() {
            super("kampfrausch", "Kampfrausch", COMMON, Material.BLAZE_POWDER,
                    "<gray>Jeder Treffer gibt <red>+2 %</red> Schaden (bis 5×). Verfällt nach 4 s ohne Treffer.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isSummon()) return;
            lastHit = System.currentTimeMillis();
            if (stacks < 5) {
                stacks++;
                clearBuff("st");
                subStat("st", StatType.DAMAGE, 0.02 * stacks);
                bar("<gold>Kampfrausch " + "●".repeat(stacks) + "<dark_gray>" + "●".repeat(5 - stacks));
            }
        }
        @Override public void onTick(int tick) {
            if (stacks > 0 && System.currentTimeMillis() - lastHit > 4000) reset();
        }
        @Override protected void roundEnd(boolean won) { reset(); }
        private void reset() { stacks = 0; clearBuff("st"); }
    }

    static final class ZweiterAtem extends ArenaMutation {
        private boolean used;
        ZweiterAtem() {
            super("zweiter-atem", "Zweiter Atem", COMMON, Material.GLISTERING_MELON_SLICE,
                    "<gray>Einmal pro Runde unter <red>30 %</red> Leben: heile <green>5</green> Leben über 5 s.", "heilung");
        }
        @Override public void onRoundStart() { used = false; }
        @Override public void onTick(int tick) {
            if (used || healthPct() >= 0.3) return;
            used = true;
            Fx.sound(loc(), Sound.ENTITY_PLAYER_BREATH, 1f, 0.8f);
            bar("<green>Zweiter Atem!");
            repeat(1, 20, 5, i -> {
                heal(1);
                Fx.particle(loc().add(0, 1, 0), Particle.HAPPY_VILLAGER, 6, 0.4, 0);
            });
        }
    }

    static final class Goldader extends ArenaMutation {
        Goldader() {
            super("goldader", "Goldader", COMMON, Material.RAW_GOLD,
                    "<gray>+10 % Goldbonus und <gold>+20 Gold</gold> für jeden Rundensieg.", "gold");
        }
        @Override public void onAcquire() { stat(StatType.GOLD_BONUS, 0.10); }
        @Override protected void roundEnd(boolean won) { if (won) ctx.addGold(owner, 20, name(), true); }
    }

    static final class Sparschwein extends ArenaMutation {
        Sparschwein() {
            super("sparschwein", "Sparschwein", COMMON, Material.DECORATED_POT,
                    "<gray>Am Rundenende erhältst du <gold>5 %</gold> deines Golds als Zinsen (max. 40).", "gold");
        }
        @Override protected void roundEnd(boolean won) {
            int interest = Math.min(40, (int) (ctx.gold(owner) * 0.05));
            if (interest > 0) ctx.addGold(owner, interest, "Zinsen", false);
        }
    }

    static final class Kopfgeldjaeger extends ArenaMutation {
        Kopfgeldjaeger() {
            super("kopfgeldjaeger", "Kopfgeldjäger", COMMON, Material.NAME_TAG,
                    "<gray>Kills geben <gold>+40 Gold</gold>, Assists <gold>+15 Gold</gold>.", "gold");
        }
        @Override public void onKill(Player victim) { ctx.addGold(owner, 40, "Kopfgeld", true); }
        @Override public void onAssist(Player victim) { ctx.addGold(owner, 15, "Kopfgeld", true); }
    }

    static final class Holzfaeller extends ArenaMutation {
        Holzfaeller() {
            super("holzfaeller", "Holzfäller", COMMON, Material.IRON_AXE,
                    "<gray>Treffer mit einer Axt verursachen <red>+1,5</red> Schaden.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && Motion.isAxe(mainHand())) {
                info.addDamage(1.5);
                Fx.blockDust(Fx.center(info.victim()), Material.OAK_LOG, 8, 0.3);
            }
        }
    }

    static final class Fechtmeister extends ArenaMutation {
        Fechtmeister() {
            super("fechtmeister", "Fechtmeister", COMMON, Material.IRON_SWORD,
                    "<gray>Schwerttreffer haben <yellow>15 %</yellow> Chance auf <red>+3</red> Schaden.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && Motion.isSword(mainHand()) && ctx.random().nextDouble() < 0.15) {
                info.addDamage(3);
                Fx.particle(Fx.center(info.victim()), Particle.ENCHANTED_HIT, 15, 0.3, 0.2);
                Fx.sound(info.victim().getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 1.3f);
            }
        }
    }

    static final class Verwurzelt extends ArenaMutation {
        Verwurzelt() {
            super("verwurzelt", "Verwurzelt", COMMON, Material.MANGROVE_ROOTS,
                    "<gray>Während du schleichst: <green>+15 %</green> Schadensreduktion und +50 % Standfestigkeit.", "verteidigung");
        }
        @Override public void onSneak(boolean s) { toggle("root", s, StatType.DAMAGE_REDUCTION, 0.15, StatType.KNOCKBACK_RESIST, 0.5); }
        @Override public void onTick(int tick) {
            if (!owner.isSneaking()) toggle("root", false, StatType.DAMAGE_REDUCTION, 0, null, 0);
            else if (tick % 10 == 0) Fx.blockDust(loc(), Material.ROOTED_DIRT, 5, 0.4);
        }
    }

    static final class Feuerfest extends ArenaMutation {
        Feuerfest() {
            super("feuerfest", "Feuerfest", COMMON, Material.MAGMA_CREAM,
                    "<gray>Schaden durch Feuer, Lava und den Feuerring ist um <green>35 %</green> verringert.", "verteidigung");
        }
        @Override public void onDamaged(DamageInfo info) {
            if (Checks.isFireLike(ctx, owner, info)) info.multiplyDamage(0.65);
        }
    }

    static final class Rammbock extends ArenaMutation {
        Rammbock() {
            super("rammbock", "Rammbock", COMMON, Material.PISTON,
                    "<gray>+20 % Rückstoß. Treffer im Sprint verursachen <red>+1</red> Schaden.", "kampf", "kontrolle");
        }
        @Override public void onAcquire() { stat(StatType.ATTACK_KNOCKBACK, 0.20); refresh(); }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && owner.isSprinting()) info.addDamage(1);
        }
    }

    static final class Vorratskoecher extends ArenaMutation {
        Vorratskoecher() {
            super("vorratskoecher", "Vorratsköcher", COMMON, Material.ARROW,
                    "<gray>Zu Beginn jeder Runde erhältst du <yellow>8 Pfeile</yellow>. +5 % Fernkampfschaden.", "fernkampf");
        }
        @Override public void onAcquire() { stat(StatType.PROJECTILE_DAMAGE, 0.05); }
        @Override public void onRoundStart() { owner.getInventory().addItem(new ItemStack(Material.ARROW, 8)); }
    }

    static final class Sanitaetstasche extends ArenaMutation {
        Sanitaetstasche() {
            super("sanitaetstasche", "Sanitätstasche", COMMON, Material.SPLASH_POTION,
                    "<gray>Zu Beginn jeder Runde erhältst du einen <light_purple>Wurftrank der Heilung</light_purple>.", "heilung");
        }
        @Override public void onRoundStart() {
            ItemStack potion = new ItemStack(Material.SPLASH_POTION);
            if (potion.getItemMeta() instanceof PotionMeta meta) {
                meta.setBasePotionType(PotionType.HEALING);
                potion.setItemMeta(meta);
            }
            owner.getInventory().addItem(potion);
        }
    }

    static final class Rachsucht extends ArenaMutation {
        private UUID grudge;
        private long until;
        Rachsucht() {
            super("rachsucht", "Rachsucht", COMMON, Material.REDSTONE,
                    "<gray>Trifft dich ein Gegner, verursacht dein nächster Treffer gegen ihn innerhalb von 3 s <red>+1,5</red> Schaden.", "kampf");
        }
        @Override public void onDamaged(DamageInfo info) {
            if (info.attacker() != null) { grudge = info.attacker().getUniqueId(); until = System.currentTimeMillis() + 3000; }
        }
        @Override public void onAttack(DamageInfo info) {
            LivingEntity v = info.victim();
            if (v.getUniqueId().equals(grudge) && System.currentTimeMillis() < until) {
                info.addDamage(1.5);
                grudge = null;
                Fx.dust(Fx.center(v), Color.fromRGB(0x8B0000), 1.2f, 10, 0.3);
            }
        }
    }

    static final class Fliegenklatsche extends ArenaMutation {
        Fliegenklatsche() {
            super("fliegenklatsche", "Fliegenklatsche", COMMON, Material.BAMBOO,
                    "<gray>Treffer gegen Gegner <yellow>in der Luft</yellow> verursachen <red>+15 %</red> Schaden.", "kampf", "kontrolle");
        }
        @Override public void onAttack(DamageInfo info) {
            if (Checks.airborne(info.victim())) info.multiplyDamage(1.15);
        }
    }

    static final class Kaltbluetig extends ArenaMutation {
        Kaltbluetig() {
            super("kaltbluetig", "Kaltblütig", COMMON, Material.BLUE_ICE,
                    "<gray>+15 % Schaden gegen Gegner mit über <yellow>80 %</yellow> Leben.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (Fx.healthPct(info.victim()) > 0.8) info.multiplyDamage(1.15);
        }
    }

    static final class Gnadenstoss extends ArenaMutation {
        Gnadenstoss() {
            super("gnadenstoss", "Gnadenstoß", COMMON, Material.BONE,
                    "<gray>+15 % Schaden gegen Gegner unter <red>35 %</red> Leben.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (Fx.healthPct(info.victim()) < 0.35) info.multiplyDamage(1.15);
        }
    }

    static final class Wachsam extends ArenaMutation {
        private boolean used;
        Wachsam() {
            super("wachsam", "Wachsam", COMMON, Material.SHIELD,
                    "<gray>Der <yellow>erste</yellow> Treffer gegen dich in jeder Runde wird um <green>60 %</green> verringert.", "verteidigung");
        }
        @Override public void onRoundStart() { used = false; }
        @Override public void onDamaged(DamageInfo info) {
            if (used || info.attacker() == null) return;
            used = true;
            info.multiplyDamage(0.4);
            Fx.sound(loc(), Sound.ITEM_SHIELD_BLOCK, 1f, 1f);
            Fx.particle(Fx.center(owner), Particle.ENCHANTED_HIT, 15, 0.4, 0.1);
        }
    }

    static final class Panzerplatte extends ArenaMutation {
        Panzerplatte() {
            super("panzerplatte", "Panzerplatte", COMMON, Material.IRON_CHESTPLATE,
                    "<gray>Kritische Treffer gegen dich verursachen <green>35 %</green> weniger Schaden. +1 Max. Leben.", "verteidigung");
        }
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, 1); refresh(); }
        @Override public void onDamaged(DamageInfo info) {
            if (info.isCritical()) {
                info.multiplyDamage(0.65);
                Fx.sound(loc(), Sound.ITEM_ARMOR_EQUIP_IRON, 0.8f, 1.5f);
            }
        }
    }

    static final class Bestienschreck extends ArenaMutation {
        Bestienschreck() {
            super("bestienschreck", "Bestienschreck", COMMON, Material.LEAD,
                    "<gray>+50 % Schaden gegen Beschwörungen. Beschwörungen fügen dir <green>30 %</green> weniger Schaden zu.", "verteidigung", "kampf");
        }
        @Override public void onAttack(DamageInfo info) { if (!(info.victim() instanceof Player) && !ctx.isEnemyTarget(owner, info.victim())) info.multiplyDamage(1.5); }
        @Override public void onDamaged(DamageInfo info) { if (info.isSummon()) info.multiplyDamage(0.7); }
    }

    // =====================================================================================
    // Aktiv
    // =====================================================================================

    static final class Ansturm extends ActiveMutation {
        Ansturm() {
            super("ansturm", "Ansturm", COMMON, Material.SADDLE,
                    "<gray>Sprinte ruckartig ca. <yellow>6 Blöcke</yellow> nach vorn.", 12, "bewegung");
        }
        @Override protected boolean activate() {
            Motion.dash(owner, 1.6, 0.25);
            Fx.sound(loc(), Sound.ENTITY_BREEZE_JUMP, 1f, 1.2f);
            repeat(0, 1, 6, i -> Fx.particle(loc().add(0, 0.3, 0), Particle.CLOUD, 3, 0.15, 0.01));
            return true;
        }
    }

    static final class Verschnaufpause extends ActiveMutation {
        Verschnaufpause() {
            super("verschnaufpause", "Verschnaufpause", COMMON, Material.BOWL,
                    "<gray>Heile <green>5</green> Leben über 2,5 s. Dabei bist du 30 % langsamer.", 25, "heilung");
        }
        @Override protected boolean activate() {
            if (owner.getHealth() >= maxHealth() - 0.1) return fail("Du hast bereits volles Leben.");
            buff(StatType.MOVE_SPEED, -0.30, 50);
            Fx.sound(loc(), Sound.ENTITY_GENERIC_EAT, 1f, 0.9f);
            repeat(1, 10, 5, i -> {
                heal(1);
                Fx.particle(loc().add(0, 1.2, 0), Particle.HEART, 1, 0.3, 0);
            });
            return true;
        }
    }

    static final class Rauchbombe extends ActiveMutation {
        Rauchbombe() {
            super("rauchbombe", "Rauchbombe", COMMON, Material.GUNPOWDER,
                    "<gray>Gegner im Umkreis von <yellow>4 Blöcken</yellow> erblinden für 2,5 s.", 20, "kontrolle");
        }
        @Override protected boolean activate() {
            var hit = Targeting.inRadius(enemies(), loc(), 4);
            if (hit.isEmpty()) return noTarget();
            Location c = loc().add(0, 1, 0);
            Fx.particle(c, Particle.CAMPFIRE_COSY_SMOKE, 60, 1.8, 0.02);
            Fx.particle(c, Particle.LARGE_SMOKE, 40, 1.5, 0.05);
            Fx.sound(c, Sound.ENTITY_GENERIC_EXTINGUISH_FIRE, 1f, 0.6f);
            for (LivingEntity p : hit) Fx.potion(p, PotionEffectType.BLINDNESS, 50, 0);
            return true;
        }
    }

    static final class Kampfschrei extends ActiveMutation {
        Kampfschrei() {
            super("kampfschrei", "Kampfschrei", COMMON, Material.RED_BANNER,
                    "<gray>5 s lang <red>+12 %</red> Schaden für dich und Verbündete in 8 Blöcken.", 25, "kampf", "team");
        }
        @Override protected boolean activate() {
            buff(StatType.DAMAGE, 0.12, 100);
            for (Player a : Targeting.inRadius(allies(), loc(), 8)) {
                ctx.stats(a).addTimed(source() + ":ally", StatType.DAMAGE, 0.12, 100);
                Fx.helix(a.getLocation(), 0.6, 2, 20, 2, l -> Fx.dust(l, Color.ORANGE, 1f, 1, 0));
            }
            Fx.sound(loc(), Sound.ITEM_GOAT_HORN_SOUND_0, 1.5f, 1f);
            Fx.helix(loc(), 0.6, 2, 24, 2, l -> Fx.dust(l, Color.RED, 1f, 1, 0));
            return true;
        }
    }

    static final class Windstoss extends ActiveMutation {
        Windstoss() {
            super("windstoss", "Windstoß", COMMON, Material.WHITE_DYE,
                    "<gray>Ein Windstoß schleudert Gegner in einem Kegel vor dir (<yellow>6 Blöcke</yellow>) kräftig zurück.", 14, "kontrolle");
        }
        @Override protected boolean activate() {
            var hit = Targeting.inCone(owner, enemies(), 6, 45);
            Location eye = eye();
            Vector dir = eye.getDirection();
            for (int i = 1; i <= 6; i++) Fx.particle(eye.clone().add(dir.clone().multiply(i)), Particle.GUST, 1, 0.2, 0);
            Fx.sound(eye, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1f, 1f);
            for (LivingEntity p : hit) Motion.knockAway(p, loc(), 1.6, 0.45);
            return true;
        }
    }

    static final class Schneegestoeber extends ActiveMutation {
        Schneegestoeber() {
            super("schneegestoeber", "Schneegestöber", COMMON, Material.SNOW,
                    "<gray>Wirf <yellow>5 Schneebälle</yellow> im Fächer. Jeder trifft für <red>1</red> Schaden und stößt leicht zurück.", 10, "fernkampf", "kontrolle");
        }
        @Override protected boolean activate() {
            Location eye = eye();
            Vector base = eye.getDirection().normalize();
            Fx.sound(eye, Sound.ENTITY_SNOWBALL_THROW, 1f, 0.8f);
            for (int i = -2; i <= 2; i++) {
                Vector v = base.clone().rotateAroundY(Math.toRadians(i * 9)).multiply(1.4);
                Missile.of(ctx, owner, eye.clone().add(base.clone().multiply(0.5)), v).gravity(0.03).life(30).radius(0.4)
                        .item(Material.SNOWBALL, 0.5f)
                        .trail(l -> Fx.particle(l, Particle.SNOWFLAKE, 1, 0, 0))
                        .onHit((l, p) -> {
                            Fx.particle(l, Particle.ITEM_SNOWBALL, 8, 0.2, 0.05);
                            if (p != null) {
                                hurt(p, 1);
                                Motion.knockAway(p, loc(), 0.4, 0.2);
                            }
                        }).launch();
            }
            return true;
        }
    }
}
