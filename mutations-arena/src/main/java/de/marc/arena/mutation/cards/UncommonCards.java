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
import de.marc.arena.mutation.core.Summons;
import de.marc.arena.mutation.core.Targeting;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Bee;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;


import static de.marc.arena.api.Rarity.UNCOMMON;

/** Ungewöhnlich: spürbare Werte, kleine Trigger-Effekte, erste einfache Aktive. */
public final class UncommonCards {

    private UncommonCards() {}

    public static void register(MutationRegistry r) {
        r.register(Blutdurst::new);
        r.register(Konter::new);
        r.register(Giftklinge::new);
        r.register(Frostbiss::new);
        r.register(Glutpfeile::new);
        r.register(Kopfschuss::new);
        r.register(Jagdinstinkt::new);
        r.register(() -> new StatMutation("ochsenkraft", "Ochsenkraft", UNCOMMON, Material.LEATHER_CHESTPLATE,
                "<gray>+5 Max. Leben, aber <red>−5 %</red> Tempo.", "verteidigung")
                .with(StatType.MAX_HEALTH, 5).with(StatType.MOVE_SPEED, -0.05));
        r.register(() -> new StatMutation("wagemut", "Wagemut", UNCOMMON, Material.BLAZE_ROD,
                "<gray>+14 % Schaden, aber <red>−2</red> Max. Leben.", "kampf")
                .with(StatType.DAMAGE, 0.14).with(StatType.MAX_HEALTH, -2));
        r.register(Lauerjaeger::new);
        r.register(Luftsprung::new);
        r.register(Pfeilsammler::new);
        r.register(Pluenderer::new);
        r.register(Dornenranke::new);
        r.register(Aderlass::new);
        r.register(Schutzengel::new);
        r.register(SeiteAnSeite::new);
        r.register(Racheschwur::new);
        r.register(Sturmlaeufer::new);
        r.register(Segelflieger::new);
        r.register(Echoschlag::new);
        r.register(Wundbrand::new);
        r.register(Antimagie::new);
        r.register(Meuchler::new);
        r.register(Bollwerk::new);
        r.register(Gezeitenbrecher::new);
        r.register(GoldeneKlinge::new);
        // aktiv
        r.register(Enterhaken::new);
        r.register(Schildwall::new);
        r.register(Giftwolke::new);
        r.register(Flammenstoss::new);
        r.register(Rueckzug::new);
        r.register(Bienenschwarm::new);
        r.register(Frostkugel::new);
        r.register(Netzwurf::new);
        r.register(SanfterRegen::new);
        r.register(TreuerWolf::new);
        r.register(Lebensfunke::new);
    }

    // =====================================================================================
    // Passiv
    // =====================================================================================

    static final class Blutdurst extends ArenaMutation {
        Blutdurst() {
            super("blutdurst", "Blutdurst", UNCOMMON, Material.RED_DYE,
                    "<gray>Kills heilen dich um <green>6</green> Leben, Assists um <green>3</green>.", "heilung");
        }
        @Override public void onKill(Player victim) { drink(6); }
        @Override public void onAssist(Player victim) { drink(3); }
        private void drink(double amount) {
            heal(amount);
            Fx.dust(Fx.center(owner), Color.fromRGB(0xAA0000), 1.4f, 25, 0.5);
            Fx.sound(loc(), Sound.ENTITY_GENERIC_DRINK, 1f, 0.7f);
        }
    }

    static final class Konter extends ArenaMutation {
        private long readyUntil, nextAllowed;
        Konter() {
            super("konter", "Konter", UNCOMMON, Material.IRON_NUGGET,
                    "<gray>Wirst du im Nahkampf getroffen, ist dein nächster Treffer innerhalb von 2 s <yellow>kritisch</yellow> (alle 4 s).", "kampf");
        }
        @Override public void onDamaged(DamageInfo info) {
            long now = System.currentTimeMillis();
            if (info.isMelee() && info.attacker() != null && now >= nextAllowed) {
                readyUntil = now + 2000;
                nextAllowed = now + 4000;
                Fx.sound(loc(), Sound.BLOCK_ANVIL_PLACE, 0.4f, 2f);
            }
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && System.currentTimeMillis() < readyUntil && !info.isCritical()) {
                readyUntil = 0;
                info.setCritical(true);
                info.multiplyDamage(1.5);
                Fx.particle(Fx.center(info.victim()), Particle.CRIT, 20, 0.3, 0.3);
            }
        }
    }

    static final class Giftklinge extends ArenaMutation {
        private int hits;
        Giftklinge() {
            super("giftklinge", "Giftklinge", UNCOMMON, Material.POISONOUS_POTATO,
                    "<gray>Jeder <yellow>4.</yellow> Nahkampftreffer vergiftet das Ziel für 3 s.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && ++hits % 4 == 0) {
                Fx.potion(info.victim(), PotionEffectType.POISON, 60, 0);
                Fx.dust(Fx.center(info.victim()), Color.fromRGB(0x4E9A06), 1.2f, 15, 0.3);
            }
        }
    }

    static final class Frostbiss extends ArenaMutation {
        Frostbiss() {
            super("frostbiss", "Frostbiss", UNCOMMON, Material.ICE,
                    "<gray>Nahkampftreffer haben <yellow>25 %</yellow> Chance, das Ziel 1,5 s stark zu verlangsamen.", "kampf", "kontrolle");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && ctx.random().nextDouble() < 0.25) {
                Fx.potion(info.victim(), PotionEffectType.SLOWNESS, 30, 1);
                info.victim().setFreezeTicks(Math.max(info.victim().getFreezeTicks(), 100));
                Fx.particle(Fx.center(info.victim()), Particle.SNOWFLAKE, 15, 0.3, 0.02);
                Fx.sound(info.victim().getLocation(), Sound.BLOCK_GLASS_BREAK, 0.5f, 1.8f);
            }
        }
    }

    static final class Glutpfeile extends ArenaMutation {
        Glutpfeile() {
            super("glutpfeile", "Glutpfeile", UNCOMMON, Material.FIRE_CHARGE,
                    "<gray>Deine Projektile setzen Ziele <red>3 s</red> in Brand. +5 % Fernkampfschaden.", "fernkampf");
        }
        @Override public void onAcquire() { stat(StatType.PROJECTILE_DAMAGE, 0.05); }
        @Override public void onShoot(org.bukkit.entity.Projectile projectile) {
            if (projectile instanceof AbstractArrow a) a.setFireTicks(200);
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isProjectile()) info.victim().setFireTicks(Math.max(info.victim().getFireTicks(), 60));
        }
    }

    static final class Kopfschuss extends ArenaMutation {
        Kopfschuss() {
            super("kopfschuss", "Kopfschuss", UNCOMMON, Material.TARGET,
                    "<gray>Projektiltreffer am <yellow>Kopf</yellow> verursachen <red>+40 %</red> Schaden.", "fernkampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (!info.isProjectile()) return;
            LivingEntity v = info.victim();
            double headY = v.getEyeLocation().getY() - 0.35;
            if (info.projectile().getLocation().getY() >= headY) {
                info.multiplyDamage(1.4);
                Fx.particle(v.getEyeLocation(), Particle.CRIT, 25, 0.2, 0.3);
                Fx.sound(owner.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1f, 2f);
                bar("<gold>Kopfschuss!");
            }
        }
    }

    static final class Jagdinstinkt extends ArenaMutation {
        Jagdinstinkt() {
            super("jagdinstinkt", "Jagdinstinkt", UNCOMMON, Material.GLOW_INK_SAC,
                    "<gray>Gegner unter <red>40 %</red> Leben leuchten. Gegen leuchtende Gegner <red>+10 %</red> Schaden.", "kampf");
        }
        @Override public void onTick(int tick) {
            for (LivingEntity p : enemies()) if (Fx.healthPct(p) < 0.4) Fx.potionQuiet(p, PotionEffectType.GLOWING, 12, 0);
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.victim().hasPotionEffect(PotionEffectType.GLOWING) || info.victim().isGlowing()) info.multiplyDamage(1.10);
        }
    }

    static final class Lauerjaeger extends ArenaMutation {
        private long sneakSince;
        private boolean charged;
        Lauerjaeger() {
            super("lauerjaeger", "Lauerjäger", UNCOMMON, Material.BLACK_DYE,
                    "<gray>Schleichst du <yellow>1,5 s</yellow>, verursacht dein nächster Treffer <red>+3</red> Schaden.", "kampf");
        }
        @Override public void onRoundStart() { charged = false; }
        @Override public void onSneak(boolean sneaking) { sneakSince = sneaking ? System.currentTimeMillis() : 0; }
        @Override public void onTick(int tick) {
            if (!charged && owner.isSneaking() && sneakSince > 0 && System.currentTimeMillis() - sneakSince > 1500) {
                charged = true;
                Fx.sound(loc(), Sound.ITEM_CROSSBOW_LOADING_END, 0.8f, 0.7f);
                bar("<dark_gray>Lauernd …");
            }
            if (charged && tick % 10 == 0) Fx.particle(loc().add(0, 0.2, 0), Particle.SMOKE, 3, 0.3, 0);
        }
        @Override public void onAttack(DamageInfo info) {
            if (charged && !info.isSummon()) {
                charged = false;
                info.addDamage(3);
                Fx.particle(Fx.center(info.victim()), Particle.SQUID_INK, 12, 0.3, 0.05);
            }
        }
    }

    static final class Luftsprung extends ArenaMutation {
        private long last;
        Luftsprung() {
            super("luftsprung", "Luftsprung", UNCOMMON, Material.SLIME_BALL,
                    "<gray>Schleiche in der Luft, um ein <aqua>zweites Mal</aqua> zu springen (alle 3 s).", "bewegung");
        }
        @Override public void onSneak(boolean sneaking) {
            long now = System.currentTimeMillis();
            if (!sneaking || now - last < 3000 || !Checks.airborne(owner)) return;
            last = now;
            Vector v = owner.getLocation().getDirection().setY(0).normalize().multiply(0.35);
            v.setY(0.62);
            owner.setVelocity(v);
            owner.setFallDistance(0);
            Fx.ring(loc(), 0.6, 12, l -> Fx.particle(l, Particle.CLOUD, 1, 0, 0));
            Fx.sound(loc(), Sound.ENTITY_BREEZE_JUMP, 0.8f, 1.5f);
        }
    }

    static final class Pfeilsammler extends ArenaMutation {
        Pfeilsammler() {
            super("pfeilsammler", "Pfeilsammler", UNCOMMON, Material.BUNDLE,
                    "<gray>Pfeile, die einen Gegner treffen, landen wieder in deinem Köcher. +8 % Fernkampfschaden.", "fernkampf");
        }
        @Override public void onAcquire() { stat(StatType.PROJECTILE_DAMAGE, 0.08); }
        @Override public void onAttack(DamageInfo info) {
            if (info.projectile() instanceof AbstractArrow a && !(a instanceof Trident)
                    && a.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED) {
                owner.getInventory().addItem(new ItemStack(Material.ARROW));
            }
        }
    }

    static final class Pluenderer extends ArenaMutation {
        Pluenderer() {
            super("pluenderer", "Plünderer", UNCOMMON, Material.GOLD_INGOT,
                    "<gray>Bei einem Kill stiehlst du dem Opfer bis zu <gold>60 Gold</gold>.", "gold");
        }
        @Override public void onKill(Player victim) {
            int amount = Math.min(60, ctx.gold(victim));
            if (amount > 0 && ctx.spendGold(victim, amount)) {
                ctx.addGold(owner, amount, "Plünderung", false);
                Fx.item(Fx.center(victim), Material.GOLD_NUGGET, 20, 0.3, 0.15);
            }
        }
    }

    static final class Dornenranke extends ArenaMutation {
        Dornenranke() {
            super("dornenranke", "Dornenranke", UNCOMMON, Material.VINE,
                    "<gray>12 % Dornen. Wer dich im Nahkampf trifft, wird 1 s verlangsamt.", "verteidigung", "kontrolle");
        }
        @Override public void onAcquire() { stat(StatType.THORNS, 0.12); }
        @Override public void onDamaged(DamageInfo info) {
            if (info.isMelee() && info.attacker() != null) {
                Fx.potion(info.attacker(), PotionEffectType.SLOWNESS, 20, 0);
                Fx.blockDust(Fx.center(info.attacker()), Material.VINE, 6, 0.3);
            }
        }
    }

    static final class Aderlass extends ArenaMutation {
        Aderlass() {
            super("aderlass", "Aderlass", UNCOMMON, Material.NETHER_WART,
                    "<gray>+6 % Krit-Chance. Kritische Treffer heilen dich um <green>1,5</green> Leben.", "heilung", "kampf");
        }
        @Override public void onAcquire() { stat(StatType.CRIT_CHANCE, 0.06); }
        @Override public void onAttack(DamageInfo info) {
            if (info.isCritical() && !info.isSummon()) {
                heal(1.5);
                Fx.line(Fx.center(info.victim()), Fx.center(owner), 0.4, l -> Fx.dust(l, Color.fromRGB(0xB00020), 0.8f, 1, 0));
            }
        }
    }

    static final class Schutzengel extends ArenaMutation {
        private boolean used;
        Schutzengel() {
            super("schutzengel", "Schutzengel", UNCOMMON, Material.GOLDEN_CARROT,
                    "<gray>Fällt dein Verbündeter unter <red>30 %</red> Leben, erhält er einmal pro Runde <yellow>4 Absorptionsherzen</yellow> für 8 s.", "team", "verteidigung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onRoundStart() { used = false; }
        @Override public void onTick(int tick) {
            if (used) return;
            for (Player a : allies()) {
                if (Fx.healthPct(a) < 0.3) {
                    used = true;
                    Fx.potion(a, PotionEffectType.ABSORPTION, 160, 1);
                    Fx.sphere(Fx.center(a), 1.2, 40, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0));
                    Fx.sound(a.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.6f);
                    ctx.actionBar(a, "<yellow>Schutzengel von " + owner.getName() + "!");
                    return;
                }
            }
        }
    }

    static final class SeiteAnSeite extends ArenaMutation {
        SeiteAnSeite() {
            super("seite-an-seite", "Seite an Seite", UNCOMMON, Material.WHITE_BANNER,
                    "<gray>Bist du höchstens 6 Blöcke von deinem Verbündeten entfernt: <red>+8 %</red> Schaden und <green>+8 %</green> Schadensreduktion.", "team");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onTick(int tick) {
            boolean near = !Targeting.inRadius(allies(), loc(), 6).isEmpty();
            toggle("near", near, StatType.DAMAGE, 0.08, StatType.DAMAGE_REDUCTION, 0.08);
            if (near && tick % 20 == 0) {
                for (Player a : allies()) Fx.line(Fx.center(owner), Fx.center(a), 0.8, l -> Fx.dust(l, Color.fromRGB(0x88CCFF), 0.6f, 1, 0));
            }
        }
    }

    static final class Racheschwur extends ArenaMutation {
        Racheschwur() {
            super("racheschwur", "Racheschwur", UNCOMMON, Material.WITHER_ROSE,
                    "<gray>Fällt dein Verbündeter, erhältst du 8 s lang <red>+25 %</red> Schaden, +20 % Tempo und heilst 4 Leben.", "team", "kampf");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onAllyDeath(Player ally) {
            if (!fighting()) return;
            buff(StatType.DAMAGE, 0.25, 160);
            buff(StatType.MOVE_SPEED, 0.20, 160);
            heal(4);
            Fx.sound(loc(), Sound.ENTITY_RAVAGER_ROAR, 1f, 1.2f);
            Fx.helix(loc(), 0.8, 2.2, 30, 3, l -> Fx.dust(l, Color.fromRGB(0x550000), 1.2f, 1, 0));
            bar("<dark_red>Rache für " + ally.getName() + "!");
        }
    }

    static final class Sturmlaeufer extends ArenaMutation {
        Sturmlaeufer() {
            super("sturmlaeufer", "Sturmläufer", UNCOMMON, Material.LIGHT_BLUE_DYE,
                    "<gray>Zu Rundenbeginn <aqua>6 s Tempo II</aqua> und Sprungkraft. +4 % Tempo.", "bewegung");
        }
        @Override public void onAcquire() { stat(StatType.MOVE_SPEED, 0.04); refresh(); }
        @Override public void onRoundStart() {
            whenCombat(() -> {
                Fx.potion(owner, PotionEffectType.SPEED, 120, 1);
                Fx.potion(owner, PotionEffectType.JUMP_BOOST, 120, 0);
            });
        }
    }

    static final class Segelflieger extends ArenaMutation {
        Segelflieger() {
            super("segelflieger", "Segelflieger", UNCOMMON, Material.PAPER,
                    "<gray>Schleiche in der Luft, um zu <aqua>gleiten</aqua>. Beim Gleiten +10 % Fernkampfschaden.", "bewegung", "fernkampf");
        }
        @Override public void onTick(int tick) {
            if (owner.isSneaking() && Checks.airborne(owner)) {
                Fx.potionQuiet(owner, PotionEffectType.SLOW_FALLING, 8, 0);
                Fx.particle(loc(), Particle.WHITE_ASH, 3, 0.4, 0);
            }
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isProjectile() && owner.hasPotionEffect(PotionEffectType.SLOW_FALLING)) info.multiplyDamage(1.10);
        }
    }

    static final class Echoschlag extends ArenaMutation {
        Echoschlag() {
            super("echoschlag", "Echoschlag", UNCOMMON, Material.ECHO_SHARD,
                    "<gray>Nahkampftreffer haben <yellow>20 %</yellow> Chance, 0,5 s später <red>40 %</red> ihres Schadens erneut zu verursachen.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (!info.isMelee() || ctx.random().nextDouble() >= 0.2) return;
            LivingEntity v = info.victim();
            double dmg = info.damage() * 0.4;
            later(10, () -> {
                if (!Checks.alive(v) || !fighting()) return;
                Fx.particle(Fx.center(v), Particle.SONIC_BOOM, 1, 0, 0);
                Fx.sound(v.getLocation(), Sound.BLOCK_SCULK_SENSOR_CLICKING, 1f, 1.5f);
                hurt(v, dmg);
            });
        }
    }

    static final class Wundbrand extends ArenaMutation {
        Wundbrand() {
            super("wundbrand", "Wundbrand", UNCOMMON, Material.SUSPICIOUS_STEW,
                    "<gray>Deine Treffer verhindern <red>2 s</red> lang jede Heilung des Ziels.", "kampf", "kontrolle");
        }
        @Override public void onAttack(DamageInfo info) {
            Player v = info.victimPlayer();
            if (v != null) {
                ctx.blockHealing(v, 40);
                Fx.particle(Fx.center(v), Particle.ASH, 8, 0.3, 0);
            }
        }
    }

    static final class Antimagie extends ArenaMutation {
        Antimagie() {
            super("antimagie", "Antimagie", UNCOMMON, Material.LAPIS_LAZULI,
                    "<gray>Schaden durch gegnerische Fähigkeiten ist um <green>30 %</green> verringert.", "verteidigung");
        }
        @Override public void onDamaged(DamageInfo info) {
            if (info.isAbility() && info.attacker() != null) {
                info.multiplyDamage(0.7);
                Fx.particle(Fx.center(owner), Particle.ENCHANT, 15, 0.4, 0.5);
            }
        }
    }

    static final class Meuchler extends ArenaMutation {
        Meuchler() {
            super("meuchler", "Meuchler", UNCOMMON, Material.SHEARS,
                    "<gray>Treffer in den <yellow>Rücken</yellow> verursachen <red>+25 %</red> Schaden.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee() && Targeting.isBehind(owner, info.victim())) {
                info.multiplyDamage(1.25);
                Fx.particle(Fx.center(info.victim()), Particle.DAMAGE_INDICATOR, 4, 0.2, 0.1);
            }
        }
    }

    static final class Bollwerk extends ArenaMutation {
        Bollwerk() {
            super("bollwerk", "Bollwerk", UNCOMMON, Material.COBBLESTONE_WALL,
                    "<gray>Treffer von <yellow>vorne</yellow> verursachen <green>15 %</green> weniger Schaden.", "verteidigung");
        }
        @Override public void onDamaged(DamageInfo info) {
            if (info.attacker() != null && Targeting.isInFront(info.attacker(), owner)) info.multiplyDamage(0.85);
        }
    }

    static final class Gezeitenbrecher extends ArenaMutation {
        Gezeitenbrecher() {
            super("gezeitenbrecher", "Gezeitenbrecher", UNCOMMON, Material.PRISMARINE_SHARD,
                    "<gray>Dreizack-Treffer +20 % Schaden. Geworfene Dreizacke lösen eine Flutwelle aus: <red>2</red> Schaden im Umkreis von 2,5 Blöcken.", "fernkampf", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            boolean thrown = info.projectile() instanceof Trident;
            if (thrown || (info.isMelee() && Motion.isTrident(mainHand()))) info.multiplyDamage(1.2);
            if (thrown) {
                Location c = info.victim().getLocation();
                Fx.particle(c.clone().add(0, 0.5, 0), Particle.SPLASH, 60, 1.2, 0.2);
                Fx.particle(c.clone().add(0, 0.5, 0), Particle.BUBBLE_POP, 30, 1, 0.1);
                Fx.sound(c, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1f, 1f);
                for (LivingEntity p : Targeting.inRadius(enemies(), c, 2.5)) if (p != info.victim()) hurt(p, 2);
            }
        }
    }

    static final class GoldeneKlinge extends ArenaMutation {
        private int hits;
        GoldeneKlinge() {
            super("goldene-klinge", "Goldene Klinge", UNCOMMON, Material.GOLDEN_SWORD,
                    "<gray>Jeder <yellow>8.</yellow> Treffer gegen Spieler bringt <gold>15 Gold</gold>.", "gold");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.victimPlayer() == null) return;
            if (++hits % 8 == 0) {
                ctx.addGold(owner, 15, name(), true);
                Fx.item(Fx.center(info.victim()), Material.GOLD_NUGGET, 8, 0.2, 0.1);
                Fx.sound(loc(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f);
            }
        }
    }

    // =====================================================================================
    // Aktiv
    // =====================================================================================

    static final class Enterhaken extends ActiveMutation {
        Enterhaken() {
            super("enterhaken", "Enterhaken", UNCOMMON, Material.IRON_CHAIN,
                    "<gray>Wirf einen Haken auf einen Block (bis <yellow>25 Blöcke</yellow>) und zieh dich hin.", 14, "bewegung");
        }
        @Override protected boolean activate() {
            Block b = Targeting.lookedBlock(owner, 25);
            if (b == null) return fail("Kein Block in Reichweite!");
            Location target = b.getLocation().add(0.5, 1.2, 0.5);
            Fx.line(eye(), target, 0.5, l -> Fx.particle(l, Particle.CRIT, 1, 0, 0));
            Fx.sound(loc(), Sound.ENTITY_FISHING_BOBBER_THROW, 1f, 0.6f);
            Fx.sound(target, Sound.BLOCK_CHAIN_PLACE, 1f, 1f);
            repeat(2, 1, 18, i -> {
                Vector to = target.toVector().subtract(owner.getLocation().toVector());
                if (to.lengthSquared() < 4) return;
                owner.setVelocity(Motion.clamp(to.normalize().multiply(1.3).add(new Vector(0, 0.12, 0))));
                owner.setFallDistance(0);
                if (i % 2 == 0) Fx.particle(loc(), Particle.CRIT, 2, 0.1, 0);
            });
            return true;
        }
    }

    static final class Schildwall extends ActiveMutation {
        Schildwall() {
            super("schildwall", "Schildwall", UNCOMMON, Material.IRON_DOOR,
                    "<gray>3 s lang <green>40 %</green> Schadensreduktion und kein Rückstoß.", 20, "verteidigung");
        }
        @Override protected boolean activate() {
            buff(StatType.DAMAGE_REDUCTION, 0.40, 60);
            buff(StatType.KNOCKBACK_RESIST, 1.0, 60);
            Fx.sound(loc(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1f, 0.8f);
            repeat(0, 5, 12, i -> Fx.ring(loc().add(0, 1, 0), 0.9, 14, l -> Fx.dust(l, Color.SILVER, 1f, 1, 0)));
            return true;
        }
    }

    static final class Giftwolke extends ActiveMutation {
        Giftwolke() {
            super("giftwolke", "Giftwolke", UNCOMMON, Material.FERMENTED_SPIDER_EYE,
                    "<gray>Hinterlässt 5 s eine Giftwolke (Radius 4): Gegner darin erleiden <red>1</red> Schaden pro Sekunde und werden verlangsamt.", 22, "kontrolle");
        }
        @Override protected boolean activate() {
            Location c = loc();
            Fx.sound(c, Sound.ENTITY_SPLASH_POTION_BREAK, 1f, 0.6f);
            repeat(0, 5, 20, true, i -> {
                for (int k = 0; k < 14; k++) {
                    double a = ctx.random().nextDouble() * Math.PI * 2, r = ctx.random().nextDouble() * 4;
                    Fx.dust(c.clone().add(Math.cos(a) * r, 0.3 + ctx.random().nextDouble(), Math.sin(a) * r), Color.fromRGB(0x5FA02E), 1.6f, 1, 0.05);
                }
                for (LivingEntity p : Targeting.inRadius(enemies(), c, 4)) {
                    Fx.potion(p, PotionEffectType.SLOWNESS, 15, 0);
                    if (i % 4 == 0) hurt(p, 1);
                }
            });
            return true;
        }
    }

    static final class Flammenstoss extends ActiveMutation {
        Flammenstoss() {
            super("flammenstoss", "Flammenstoß", UNCOMMON, Material.BLAZE_POWDER,
                    "<gray>Speit Flammen in einem Kegel (<yellow>5 Blöcke</yellow>): <red>3</red> Schaden und 3 s Brand.", 14, "kampf");
        }
        @Override protected boolean activate() {
            Location eye = eye();
            Vector dir = eye.getDirection();
            for (int i = 0; i < 40; i++) {
                Vector v = dir.clone().add(new Vector(ctx.random().nextGaussian(), ctx.random().nextGaussian(), ctx.random().nextGaussian()).multiply(0.15)).normalize();
                eye.getWorld().spawnParticle(Particle.FLAME, eye, 0, v.getX(), v.getY(), v.getZ(), 0.35 + ctx.random().nextDouble() * 0.2);
            }
            Fx.sound(eye, Sound.ENTITY_BLAZE_SHOOT, 1f, 0.8f);
            for (LivingEntity p : Targeting.inCone(owner, enemies(), 5, 40)) {
                hurt(p, 3);
                p.setFireTicks(Math.max(p.getFireTicks(), 60));
            }
            return true;
        }
    }

    static final class Rueckzug extends ActiveMutation {
        Rueckzug() {
            super("rueckzug", "Rückzug", UNCOMMON, Material.RABBIT_HIDE,
                    "<gray>Springe weit nach hinten und erhalte 2 s <aqua>Tempo III</aqua>.", 12, "bewegung");
        }
        @Override protected boolean activate() {
            Vector back = owner.getLocation().getDirection().setY(0).normalize().multiply(-1.4).setY(0.5);
            owner.setVelocity(Motion.clamp(back));
            Fx.potion(owner, PotionEffectType.SPEED, 40, 2);
            Fx.particle(loc(), Particle.CLOUD, 15, 0.3, 0.05);
            Fx.sound(loc(), Sound.ENTITY_RABBIT_JUMP, 1f, 0.8f);
            return true;
        }
    }

    static final class Bienenschwarm extends ActiveMutation {
        Bienenschwarm() {
            super("bienenschwarm", "Bienenschwarm", UNCOMMON, Material.HONEYCOMB,
                    "<gray>Beschwört <yellow>3 wütende Bienen</yellow> für 10 s (je 6 Leben, 2 Schaden).", 30, "beschwoerung");
        }
        @Override protected boolean activate() {
            if (nearest(30) == null) return noTarget();
            Fx.sound(loc(), Sound.ENTITY_BEE_LOOP_AGGRESSIVE, 1f, 1f);
            for (int i = 0; i < 3; i++) {
                Location at = loc().add(ctx.random().nextDouble() - .5, 1.8, ctx.random().nextDouble() - .5);
                Summons.spawn(ctx, owner, at, Bee.class, "Biene", 6, 2, 200, b -> b.setAnger(400));
            }
            return true;
        }
    }

    static final class Frostkugel extends ActiveMutation {
        Frostkugel() {
            super("frostkugel", "Frostkugel", UNCOMMON, Material.SNOW_BLOCK,
                    "<gray>Schleudert eine Frostkugel: <red>3</red> Schaden und 2 s starke Verlangsamung.", 10, "fernkampf", "kontrolle");
        }
        @Override protected boolean activate() {
            Fx.sound(eye(), Sound.ENTITY_SNOW_GOLEM_SHOOT, 1f, 0.7f);
            Missile.fromEye(ctx, owner, 1.5).life(30).radius(0.5).item(Material.BLUE_ICE, 0.4f)
                    .trail(l -> { Fx.particle(l, Particle.SNOWFLAKE, 3, 0.1, 0); Fx.dust(l, Color.fromRGB(0xA0E0FF), 1f, 1, 0.05); })
                    .onHit((l, p) -> {
                        Fx.particle(l, Particle.ITEM_SNOWBALL, 20, 0.4, 0.1);
                        Fx.sound(l, Sound.BLOCK_GLASS_BREAK, 1f, 1.4f);
                        if (p != null) {
                            hurt(p, 3);
                            Fx.potion(p, PotionEffectType.SLOWNESS, 40, 2);
                            p.setFreezeTicks(Math.max(p.getFreezeTicks(), 160));
                        }
                    }).launch();
            return true;
        }
    }

    static final class Netzwurf extends ActiveMutation {
        Netzwurf() {
            super("netzwurf", "Netzwurf", UNCOMMON, Material.COBWEB,
                    "<gray>Wirf ein Netz: Ein getroffener Gegner hängt <yellow>2 s</yellow> in Spinnweben fest.", 18, "kontrolle");
        }
        @Override protected boolean activate() {
            Fx.sound(eye(), Sound.ENTITY_SPIDER_AMBIENT, 1f, 1.4f);
            Missile.fromEye(ctx, owner, 1.3).gravity(0.02).life(30).radius(0.5).item(Material.COBWEB, 0.6f)
                    .trail(l -> Fx.particle(l, Particle.ITEM_COBWEB, 2, 0.1, 0))
                    .onHit((l, p) -> {
                        if (p == null) return;
                        Block feet = p.getLocation().getBlock();
                        placeTemp(feet, Material.COBWEB, 40, true);
                        placeTemp(feet.getRelative(0, 1, 0), Material.COBWEB, 40, true);
                        p.setVelocity(new Vector());
                        Fx.sound(p.getLocation(), Sound.BLOCK_WOOL_PLACE, 1f, 0.6f);
                    }).launch();
            return true;
        }
    }

    static final class SanfterRegen extends ActiveMutation {
        SanfterRegen() {
            super("sanfter-regen", "Sanfter Regen", UNCOMMON, Material.LILY_PAD,
                    "<gray>Heilt dich und Verbündete in 6 Blöcken um <green>5</green> Leben über 3 s.", 30, "heilung", "team");
        }
        @Override protected boolean activate() {
            Fx.sound(loc(), Sound.WEATHER_RAIN_ABOVE, 1f, 1.4f);
            Fx.sound(loc(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
            repeat(0, 12, 5, i -> {
                Location c = loc();
                Fx.particle(c.clone().add(0, 3, 0), Particle.FALLING_WATER, 40, 3, 0.1, 3, 0);
                heal(1);
                for (Player a : Targeting.inRadius(allies(), c, 6)) {
                    ctx.heal(a, 1);
                    Fx.particle(a.getLocation().add(0, 1.5, 0), Particle.HAPPY_VILLAGER, 4, 0.3, 0);
                }
                Fx.particle(c.clone().add(0, 1.5, 0), Particle.HAPPY_VILLAGER, 4, 0.3, 0);
            });
            return true;
        }
    }

    static final class TreuerWolf extends ActiveMutation {
        TreuerWolf() {
            super("treuer-wolf", "Treuer Wolf", UNCOMMON, Material.BONE,
                    "<gray>Ruft einen <yellow>Kampfwolf</yellow> für 20 s (12 Leben, 3 Schaden).", 40, "beschwoerung");
        }
        @Override protected boolean activate() {
            Fx.sound(loc(), Sound.ENTITY_WOLF_GROWL, 1f, 1f);
            Summons.spawn(ctx, owner, loc().add(owner.getLocation().getDirection().setY(0).normalize()), Wolf.class,
                    "Kampfwolf", 12, 3, 400, w -> w.setAngry(true));
            return true;
        }
    }

    static final class Lebensfunke extends ActiveMutation {
        Lebensfunke() {
            super("lebensfunke", "Lebensfunke", UNCOMMON, Material.GLOWSTONE_DUST,
                    "<gray>Schicke deinem Verbündeten (bis 25 Blöcke) einen Lebensfunken: Er heilt sofort <green>5</green> Leben.", 25, "team", "heilung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override protected boolean activate() {
            Player target = null;
            for (Player a : Targeting.inRadius(allies(), loc(), 25)) {
                if (a.getHealth() < Fx.maxHealth(a) && (target == null || Fx.healthPct(a) < Fx.healthPct(target))) target = a;
            }
            if (target == null) return fail("Kein verletzter Verbündeter in Reichweite!");
            Player t = target;
            Fx.line(Fx.center(owner), Fx.center(t), 0.3, l -> Fx.dust(l, Color.fromRGB(0x7CFC00), 0.9f, 1, 0));
            Fx.sound(loc(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.8f);
            ctx.heal(t, 5);
            Fx.particle(t.getLocation().add(0, 1.2, 0), Particle.HEART, 5, 0.4, 0);
            Fx.sound(t.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.8f);
            return true;
        }
    }
}
