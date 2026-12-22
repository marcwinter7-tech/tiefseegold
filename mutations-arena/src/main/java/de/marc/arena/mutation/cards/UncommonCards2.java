package de.marc.arena.mutation.cards;

import de.marc.arena.api.*;
import de.marc.arena.mutation.core.*;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;

import static de.marc.arena.api.Rarity.UNCOMMON;

/** Ungewöhnlich, zweiter Satz (35 Karten). */
public final class UncommonCards2 {

    private UncommonCards2() {}

    public static void register(MutationRegistry r) {
        r.register(() -> new StatMutation("blutsauger", "Blutsauger", UNCOMMON, Material.BEETROOT,
                "<gray>Du heilst dich um 7 % deines Schadens.", "heilung").with(StatType.LIFESTEAL, 0.07));
        r.register(() -> new StatMutation("taenzer", "Tänzer", UNCOMMON, Material.JUKEBOX,
                "<gray>8 % Ausweichen und +4 % Tempo.", "verteidigung", "bewegung").with(StatType.DODGE_CHANCE, 0.08).with(StatType.MOVE_SPEED, 0.04));
        r.register(Doppelschlag::new);
        r.register(Eisklinge::new);
        r.register(Brandbeschleuniger::new);
        r.register(Blitzableiter::new);
        r.register(Kettenreaktion::new);
        r.register(Magnetfeld::new);
        r.register(Fluchtreflex::new);
        r.register(Revanche::new);
        r.register(Blutung::new);
        r.register(Stoersender::new);
        r.register(Steinhaut::new);
        r.register(Wuchtpfeile::new);
        r.register(Giftpfeile::new);
        r.register(Fesselpfeil::new);
        r.register(Sperrfeuer::new);
        r.register(Goldruestung::new);
        r.register(Schatzkarte::new);
        r.register(Silberfischnest::new);
        r.register(GeteiltesLeid::new);
        r.register(Lagerfeuer::new);
        r.register(LetzterGruss::new);
        r.register(Wutausbruch::new);
        r.register(Eisbrecher::new);
        r.register(Panzerknacker::new);
        // aktiv
        r.register(Rammstoss::new);
        r.register(Steinwurf::new);
        r.register(Kaeltewelle::new);
        r.register(Heiltrunk::new);
        r.register(Sprungstoss::new);
        r.register(Adrenalinstoss::new);
        r.register(Blendgranate::new);
        r.register(Strohpuppe::new);
        r.register(Magnet::new);
    }

    static final class Doppelschlag extends ArenaMutation {
        Doppelschlag() { super("doppelschlag", "Doppelschlag", UNCOMMON, Material.GOLDEN_AXE, "<gray>15 % Chance, dass ein Nahkampftreffer mit <red>40 %</red> Schaden nachschlägt.", "kampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isMelee() || ctx.random().nextDouble() >= 0.15) return;
            LivingEntity v = i.victim();
            double d = i.damage() * 0.4;
            later(5, () -> { if (inFight(v)) { hurt(v, d); Fx.particle(Fx.center(v), Particle.SWEEP_ATTACK, 1, 0.1, 0); Fx.sound(v.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.5f); } });
        }
    }

    static final class Eisklinge extends ArenaMutation {
        private int hits;
        Eisklinge() { super("eisklinge", "Eisklinge", UNCOMMON, Material.IRON_SHOVEL, "<gray>Jeder <yellow>6.</yellow> Nahkampftreffer friert das Ziel 0,8 s ein.", "kampf", "kontrolle"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isMelee() || ++hits % 6 != 0) return;
            freeze(i.victim(), 16);
            Fx.particle(Fx.center(i.victim()), Particle.SNOWFLAKE, 25, 0.4, 0.05);
            Fx.sound(i.victim().getLocation(), Sound.BLOCK_GLASS_BREAK, 0.8f, 1.5f);
        }
    }

    static final class Brandbeschleuniger extends ArenaMutation {
        Brandbeschleuniger() { super("brandbeschleuniger", "Brandbeschleuniger", UNCOMMON, Material.COAL, "<gray>Brennende Gegner erleiden von dir <red>16 %</red> mehr Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.victim().getFireTicks() > 0) { i.multiplyDamage(1.16); Fx.particle(Fx.center(i.victim()), Particle.FLAME, 8, 0.3, 0.05); } }
    }

    static final class Blitzableiter extends ArenaMutation {
        Blitzableiter() { super("blitzableiter", "Blitzableiter", UNCOMMON, Material.COPPER_INGOT, "<gray>Trifft dich eine Fähigkeit, laden deine eigenen <aqua>2 s</aqua> schneller. 10 % weniger Fähigkeitsschaden.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) {
            if (!i.isAbility() || i.attacker() == null) return;
            if (!i.isTrueDamage()) i.multiplyDamage(0.9);
            ctx.reduceCooldown(owner, null, 2);
            Fx.particle(Fx.center(owner), Particle.ELECTRIC_SPARK, 12, 0.4, 0.1);
        }
    }

    static final class Kettenreaktion extends ArenaMutation {
        Kettenreaktion() { super("kettenreaktion", "Kettenreaktion", UNCOMMON, Material.REDSTONE_LAMP, "<gray>Besiegte Gegner explodieren: <red>4</red> Schaden im Umkreis von 4 Blöcken.", "kampf"); }
        @Override public void onKill(Player victim) {
            Location c = victim.getLocation();
            Fx.particle(c.clone().add(0, 1, 0), Particle.EXPLOSION, 2, 0.4, 0);
            Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.3f);
            for (LivingEntity e : Targeting.inRadius(enemies(), c, 4)) if (e != victim) hurt(e, 4);
        }
    }

    static final class Magnetfeld extends ArenaMutation {
        Magnetfeld() { super("magnetfeld", "Magnetfeld", UNCOMMON, Material.LODESTONE, "<gray><yellow>18 %</yellow> der Projektile prallen wirkungslos an dir ab.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) {
            if (!i.isProjectile() || ctx.random().nextDouble() >= 0.18) return;
            i.setCancelled(true);
            Fx.ring(Fx.center(owner), 0.9, 16, l -> Fx.particle(l, Particle.ELECTRIC_SPARK, 1, 0, 0));
            Fx.sound(loc(), Sound.ITEM_SHIELD_BLOCK, 0.8f, 1.7f);
        }
    }

    static final class Fluchtreflex extends ArenaMutation {
        private long next;
        Fluchtreflex() { super("fluchtreflex", "Fluchtreflex", UNCOMMON, Material.RABBIT, "<gray>Bringt dich ein Treffer unter 40 % Leben, rennst du 3 s lang <aqua>40 %</aqua> schneller (alle 12 s).", "bewegung"); }
        @Override public void onDamaged(DamageInfo i) {
            if (System.currentTimeMillis() < next) return;
            later(1, () -> {
                if (!fighting() || healthPct() >= 0.4 || System.currentTimeMillis() < next) return;
                next = System.currentTimeMillis() + 12000;
                buff(StatType.MOVE_SPEED, 0.4, 60);
                Fx.particle(loc(), Particle.CLOUD, 15, 0.4, 0.05);
            });
        }
    }

    static final class Revanche extends ArenaMutation {
        private long until;
        Revanche() { super("revanche", "Revanche", UNCOMMON, Material.CARROT_ON_A_STICK, "<gray>Nach einem harten Treffer gegen dich (ab 5 Schaden) macht dein nächster Treffer in 4 s <red>+22 %</red>.", "kampf"); }
        @Override public void onDamaged(DamageInfo i) { if (i.attacker() != null && i.damage() >= 5) until = System.currentTimeMillis() + 4000; }
        @Override public void onAttack(DamageInfo i) { if (System.currentTimeMillis() < until && !i.isSummon()) { until = 0; i.multiplyDamage(1.22); Fx.particle(Fx.center(i.victim()), Particle.ANGRY_VILLAGER, 3, 0.3, 0); } }
    }

    static final class Blutung extends ArenaMutation {
        private final Set<java.util.UUID> bleeding = new HashSet<>();
        Blutung() { super("blutung", "Blutung", UNCOMMON, Material.RED_TULIP, "<gray>22 % Chance: Das Ziel blutet 3 s und verliert <red>3</red> Leben (nicht stapelbar).", "kampf"); }
        @Override public void onRoundStart() { bleeding.clear(); }
        @Override public void onAttack(DamageInfo i) {
            LivingEntity v = i.victim();
            if (!i.isMelee() || ctx.random().nextDouble() >= 0.22 || !bleeding.add(v.getUniqueId())) return;
            repeat(20, 20, 3, n -> { if (inFight(v)) { hurt(v, 1); Fx.dust(Fx.center(v), Color.fromRGB(0xA00012), 1.2f, 10, 0.3); } });
            later(62, () -> bleeding.remove(v.getUniqueId()));
        }
    }

    static final class Stoersender extends ArenaMutation {
        Stoersender() { super("stoersender", "Störsender", UNCOMMON, Material.COMPARATOR, "<gray>12 % Chance: Dein Treffer verhindert 3 s lang jede Heilung des Gegners.", "kampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (i.victimPlayer() == null || i.isSummon() || ctx.random().nextDouble() >= 0.12) return;
            ctx.blockHealing(i.victimPlayer(), 60);
            tell(i.victim(), "<red>Heilung gestört!");
            Fx.dust(Fx.center(i.victim()), Color.fromRGB(0x6B1F7A), 1.3f, 12, 0.4);
        }
    }

    static final class Steinhaut extends ArenaMutation {
        private int stacks;
        private long last;
        Steinhaut() { super("steinhaut", "Steinhaut", UNCOMMON, Material.COBBLESTONE, "<gray>Jeder Treffer gegen dich härtet dich ab: 3 % weniger Schaden, bis zu 5-mal, hält 4 s.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) {
            if (i.attacker() == null) return;
            long now = System.currentTimeMillis();
            if (now - last > 4000) stacks = 0;
            i.multiplyDamage(1 - 0.03 * stacks);
            stacks = Math.min(5, stacks + 1);
            last = now;
            Fx.blockDust(Fx.center(owner), Material.COBBLESTONE, 3 * stacks, 0.3);
        }
    }

    static final class Wuchtpfeile extends ArenaMutation {
        Wuchtpfeile() { super("wuchtpfeile", "Wuchtpfeile", UNCOMMON, Material.PISTON, "<gray>Projektiltreffer stoßen Gegner kräftig zurück. +5 % Fernkampfschaden.", "fernkampf"); }
        @Override public void onAcquire() { stat(StatType.PROJECTILE_DAMAGE, 0.05); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile()) { LivingEntity v = i.victim(); later(1, () -> Motion.knockAway(v, loc(), 0.8, 0.3)); } }
    }

    static final class Giftpfeile extends ArenaMutation {
        Giftpfeile() { super("giftpfeile", "Giftpfeile", UNCOMMON, Material.LINGERING_POTION, "<gray>35 % Chance: Dein Projektil vergiftet das Ziel 3 s.", "fernkampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile() && ctx.random().nextDouble() < 0.35) Fx.potion(i.victim(), PotionEffectType.POISON, 60, 0); }
    }

    static final class Fesselpfeil extends ArenaMutation {
        private int hits;
        Fesselpfeil() { super("fesselpfeil", "Fesselpfeil", UNCOMMON, Material.FISHING_ROD, "<gray>Jeder <yellow>4.</yellow> Projektiltreffer hält das Ziel 1 s fest.", "fernkampf", "kontrolle"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isProjectile() || ++hits % 4 != 0) return;
            freeze(i.victim(), 20);
            Fx.ring(i.victim().getLocation().add(0, 0.2, 0), 0.8, 14, l -> Fx.dust(l, Color.fromRGB(0xC8B48A), 1.1f, 1, 0));
        }
    }

    static final class Sperrfeuer extends ArenaMutation {
        private int stacks;
        private long last;
        Sperrfeuer() { super("sperrfeuer", "Sperrfeuer", UNCOMMON, Material.DROPPER, "<gray>Jeder Projektiltreffer in Folge macht 6 % mehr Schaden (max. 30 %, Pause höchstens 6 s).", "fernkampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isProjectile()) return;
            long now = System.currentTimeMillis();
            if (now - last > 6000) stacks = 0;
            i.multiplyDamage(1 + 0.06 * stacks);
            stacks = Math.min(5, stacks + 1);
            last = now;
        }
    }

    static final class Goldruestung extends ArenaMutation {
        Goldruestung() { super("goldruestung", "Goldrüstung", UNCOMMON, Material.GOLDEN_CHESTPLATE, "<gray>Pro <gold>400 Gold</gold> auf dem Konto nimmst du 2 % weniger Schaden (max. 10 %).", "gold", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) { i.multiplyDamage(1 - Math.min(0.10, 0.02 * (ctx.gold(owner) / 400))); }
    }

    static final class Schatzkarte extends ArenaMutation {
        Schatzkarte() { super("schatzkarte", "Schatzkarte", UNCOMMON, Material.FILLED_MAP, "<gray>Nach jeder Runde 30 % Chance auf einen Schatz von <gold>160 Gold</gold>.", "gold"); }
        @Override protected void roundEnd(boolean won) {
            if (ctx.random().nextDouble() >= 0.30) return;
            ctx.addGold(owner, 160, name(), false);
            bar("<gold><bold>Schatz gefunden!</bold> +160 Gold");
        }
    }

    static final class Silberfischnest extends ArenaMutation {
        private boolean used;
        Silberfischnest() { super("silberfischnest", "Silberfischnest", UNCOMMON, Material.INFESTED_STONE, "<gray>Fällst du unter die Hälfte deines Lebens, kriechen einmal pro Runde <yellow>3 Silberfische</yellow> für dich hervor (10 s).", "beschwoerung"); }
        @Override public void onRoundStart() { used = false; }
        @Override public void onTick(int tick) {
            if (used || healthPct() >= 0.5) return;
            used = true;
            for (int k = 0; k < 3; k++) Summons.spawn(ctx, owner, loc(), Silverfish.class, "Silberfisch", 6, 1.5, 200, null);
        }
    }

    static final class GeteiltesLeid extends ArenaMutation {
        GeteiltesLeid() { super("geteiltes-leid", "Geteiltes Leid", UNCOMMON, Material.PINK_DYE, "<gray>Steht dein Verbündeter in 12 Blöcken, nimmst du 12 % weniger Schaden, und er heilt 1 Leben, wenn du hart getroffen wirst.", "team", "verteidigung"); }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onDamaged(DamageInfo i) {
            for (Player a : Targeting.inRadius(allies(), loc(), 12)) {
                i.multiplyDamage(0.88);
                if (i.damage() >= 5) ctx.heal(a, 1);
                return;
            }
        }
    }

    static final class Lagerfeuer extends ArenaMutation {
        Lagerfeuer() { super("lagerfeuer", "Lagerfeuer", UNCOMMON, Material.CAMPFIRE, "<gray>Steht dein Verbündeter in 6 Blöcken, heilt ihr beide 0,5 Leben alle 2 s.", "team", "heilung"); }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onTick(int tick) {
            if (tick % 40 != 0) return;
            for (Player a : Targeting.inRadius(allies(), loc(), 6)) {
                heal(0.5);
                ctx.heal(a, 0.5);
                Fx.particle(loc().add(0, 0.3, 0), Particle.CAMPFIRE_COSY_SMOKE, 1, 0.2, 0.01);
            }
        }
    }

    static final class LetzterGruss extends ArenaMutation {
        LetzterGruss() { super("letzter-gruss", "Letzter Gruß", UNCOMMON, Material.JACK_O_LANTERN, "<gray>Scheidest du aus, bekommt dein Bezwinger <red>6</red> wahren Schaden (tötet nicht).", "chaos"); }
        @Override public void onDeath(Player killer) {
            if (killer == null || !ctx.isFighting(killer)) return;
            double d = Math.min(6, killer.getHealth() - 1);
            Fx.particle(killer.getLocation().add(0, 1, 0), Particle.SOUL_FIRE_FLAME, 30, 0.4, 0.05);
            Fx.sound(killer.getLocation(), Sound.ENTITY_VEX_CHARGE, 1f, 0.7f);
            if (d > 0) hurtTrue(killer, d);
        }
    }

    static final class Wutausbruch extends ArenaMutation {
        private double taken;
        private int stacks;
        Wutausbruch() { super("wutausbruch", "Wutausbruch", UNCOMMON, Material.NETHERRACK, "<gray>Pro 6 erlittenem Schaden machst du in dieser Runde 4 % mehr Schaden (max. 20 %).", "kampf"); }
        @Override public void onRoundStart() { taken = 0; stacks = 0; }
        @Override public void onDamaged(DamageInfo i) {
            if (i.attacker() == null) return;
            taken += i.damage();
            stacks = Math.min(5, (int) (taken / 6));
        }
        @Override public void onAttack(DamageInfo i) { i.multiplyDamage(1 + 0.04 * stacks); }
    }

    static final class Eisbrecher extends ArenaMutation {
        Eisbrecher() { super("eisbrecher", "Eisbrecher", UNCOMMON, Material.DIAMOND_PICKAXE, "<gray>Verlangsamte oder frierende Gegner erleiden von dir <red>18 %</red> mehr Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.victim().hasPotionEffect(PotionEffectType.SLOWNESS) || i.victim().getFreezeTicks() > 40) i.multiplyDamage(1.18); }
    }

    static final class Panzerknacker extends ArenaMutation {
        private int hits;
        Panzerknacker() { super("panzerknacker", "Panzerknacker", UNCOMMON, Material.IRON_PICKAXE, "<gray>Jeder <yellow>4.</yellow> Nahkampftreffer macht zusätzlich <red>1,5</red> wahren Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isMelee() || ++hits % 4 != 0) return;
            LivingEntity v = i.victim();
            later(2, () -> { if (inFight(v)) { hurtTrue(v, 1.5); Fx.particle(Fx.center(v), Particle.CRIT, 15, 0.3, 0.3); Fx.sound(v.getLocation(), Sound.ITEM_SHIELD_BREAK, 0.6f, 1.2f); } });
        }
    }

    static final class Rammstoss extends ActiveMutation {
        Rammstoss() { super("rammstoss", "Rammstoß", UNCOMMON, Material.MINECART, "<gray>Du stürmst los und rammst den ersten Gegner: <red>4</red> Schaden und Rückstoß.", 14, "bewegung", "kampf"); }
        @Override protected boolean activate() {
            Vector d = loc().getDirection().setY(0);
            if (d.lengthSquared() < 0.01) d = new Vector(1, 0, 0);
            Vector dir = d.normalize();
            boolean[] hit = {false};
            Fx.sound(loc(), Sound.ENTITY_GOAT_LONG_JUMP, 1f, 0.8f);
            repeat(1, 1, 9, i -> {
                if (hit[0]) return;
                owner.setVelocity(dir.clone().multiply(0.95).setY(Math.min(0.1, owner.getVelocity().getY())));
                Fx.particle(loc(), Particle.CLOUD, 2, 0.2, 0.01);
                for (LivingEntity e : Targeting.inRadius(enemies(), loc(), 1.8)) {
                    hit[0] = true;
                    hurt(e, 4);
                    Motion.knockAway(e, loc(), 1.0, 0.4);
                    Fx.sound(loc(), Sound.ENTITY_GOAT_RAM_IMPACT, 1f, 1f);
                    return;
                }
            });
            return true;
        }
    }

    static final class Steinwurf extends ActiveMutation {
        Steinwurf() { super("steinwurf", "Steinwurf", UNCOMMON, Material.ANDESITE, "<gray>Schleudert einen Felsbrocken im Bogen: <red>5</red> Schaden und 1,5 s Verlangsamung.", 12, "fernkampf"); }
        @Override protected boolean activate() {
            Fx.sound(eye(), Sound.ENTITY_SNOWBALL_THROW, 1f, 0.5f);
            Missile.fromEye(ctx, owner, 1.3).gravity(0.04).life(60).radius(0.7).item(Material.ANDESITE, 0.8f)
                    .trail(l -> Fx.blockDust(l, Material.ANDESITE, 2, 0.1))
                    .onHit((l, p) -> {
                        Fx.blockDust(l, Material.ANDESITE, 40, 0.6);
                        Fx.sound(l, Sound.BLOCK_STONE_BREAK, 1.2f, 0.6f);
                        if (p != null) { hurt(p, 5); Fx.potion(p, PotionEffectType.SLOWNESS, 30, 1); }
                    }).launch();
            return true;
        }
    }

    static final class Kaeltewelle extends ActiveMutation {
        Kaeltewelle() { super("kaeltewelle", "Kältewelle", UNCOMMON, Material.POWDER_SNOW_BUCKET, "<gray>Eine Kältewelle nach vorne (6 Blöcke): <red>3</red> Schaden und 2 s Verlangsamung.", 15, "kontrolle"); }
        @Override protected boolean activate() {
            Vector d = eye().getDirection();
            for (int k = 1; k <= 6; k++) { int kk = k; later(k, () -> Fx.particle(eye().add(d.clone().multiply(kk)), Particle.SNOWFLAKE, 14, 0.18 * kk, 0.02)); }
            Fx.sound(eye(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 0.7f);
            for (LivingEntity e : Targeting.inCone(owner, enemies(), 6, 40)) {
                hurt(e, 3);
                Fx.potion(e, PotionEffectType.SLOWNESS, 40, 1);
                e.setFreezeTicks(Math.max(e.getFreezeTicks(), 120));
            }
            return true;
        }
    }

    static final class Heiltrunk extends ActiveMutation {
        Heiltrunk() { super("heiltrunk", "Heiltrunk", UNCOMMON, Material.POTION, "<gray>Heilt dich über 3 s um <green>6</green> Leben.", 24, "heilung"); }
        @Override protected boolean activate() {
            if (healthPct() > 0.98) return fail("Du hast volles Leben!");
            Fx.sound(loc(), Sound.ENTITY_GENERIC_DRINK, 1f, 1f);
            repeat(1, 10, 6, i -> { heal(1); Fx.particle(Fx.center(owner), Particle.HEART, 1, 0.4, 0); });
            return true;
        }
    }

    static final class Sprungstoss extends ActiveMutation {
        Sprungstoss() { super("sprungstoss", "Sprungstoß", UNCOMMON, Material.SLIME_BLOCK, "<gray>Du springst weit nach vorne. Bei der Landung: <red>3</red> Schaden in 3 Blöcken. Kein Sturzschaden.", 13, "bewegung"); }
        @Override protected boolean activate() {
            Vector v = loc().getDirection().setY(0);
            if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
            owner.setVelocity(v.normalize().multiply(0.9).setY(0.85));
            Fx.sound(loc(), Sound.ENTITY_SLIME_JUMP, 1f, 0.8f);
            boolean[] done = {false};
            repeat(8, 2, 40, i -> {
                owner.setFallDistance(0);
                if (done[0] || !Targeting.onGround(owner)) return;
                done[0] = true;
                Fx.ring(loc().add(0, 0.2, 0), 2.5, 26, l -> Fx.particle(l, Particle.CLOUD, 1, 0, 0.02));
                Fx.sound(loc(), Sound.ENTITY_SLIME_SQUISH, 1f, 0.6f);
                for (LivingEntity e : Targeting.inRadius(enemies(), loc(), 3)) hurt(e, 3);
            });
            return true;
        }
    }

    static final class Adrenalinstoss extends ActiveMutation {
        Adrenalinstoss() { super("adrenalinstoss", "Adrenalinstoß", UNCOMMON, Material.COOKIE, "<gray>5 s lang: <red>+18 %</red> Schaden und <aqua>+15 %</aqua> Tempo.", 25, "kampf"); }
        @Override protected boolean activate() {
            buff("a", StatType.DAMAGE, 0.18, 100);
            buff("b", StatType.MOVE_SPEED, 0.15, 100);
            Fx.sound(loc(), Sound.ENTITY_RAVAGER_ROAR, 0.6f, 1.6f);
            Fx.particle(Fx.center(owner), Particle.ANGRY_VILLAGER, 6, 0.5, 0);
            return true;
        }
    }

    static final class Blendgranate extends ActiveMutation {
        Blendgranate() { super("blendgranate", "Blendgranate", UNCOMMON, Material.GLOWSTONE, "<gray>Wirf eine Granate: Gegner in 4 Blöcken sind <yellow>2 s</yellow> geblendet.", 22, "kontrolle"); }
        @Override protected boolean activate() {
            Missile.fromEye(ctx, owner, 1.0).gravity(0.045).life(40).radius(0.5).item(Material.GLOWSTONE, 0.45f)
                    .onEnd(l -> {
                        Fx.particle(l, Particle.END_ROD, 60, 0.6, 0.25);
                        Fx.sound(l, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.2f, 1.4f);
                        for (LivingEntity e : Targeting.inRadius(enemies(), l, 4)) { Fx.potion(e, PotionEffectType.BLINDNESS, 40, 0); hurt(e, 1); }
                    }).launch();
            return true;
        }
    }

    static final class Strohpuppe extends ActiveMutation {
        Strohpuppe() { super("strohpuppe", "Strohpuppe", UNCOMMON, Material.CARVED_PUMPKIN, "<gray>Lässt einen Doppelgänger zurück, der 6 s zuschlägt. Du bist dabei 2 s unsichtbar.", 24, "beschwoerung"); }
        @Override protected boolean activate() {
            Summons.clone(ctx, owner, loc(), 10, 1.5, 120);
            Fx.potion(owner, PotionEffectType.INVISIBILITY, 40, 0);
            Fx.particle(loc().add(0, 1, 0), Particle.LARGE_SMOKE, 25, 0.4, 0.03);
            return true;
        }
    }

    static final class Magnet extends ActiveMutation {
        Magnet() { super("magnet", "Magnet", UNCOMMON, Material.IRON_INGOT, "<gray>Zieht alle Gegner in 9 Blöcken ein Stück zu dir und macht <red>2</red> Schaden.", 16, "kontrolle"); }
        @Override protected boolean activate() {
            var near = Targeting.inRadius(enemies(), loc(), 9);
            if (near.isEmpty()) return noTarget();
            Fx.sound(loc(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.8f);
            for (LivingEntity e : near) {
                Fx.line(Fx.center(e), Fx.center(owner), 0.5, l -> Fx.particle(l, Particle.ELECTRIC_SPARK, 1, 0, 0));
                hurt(e, 2);
                Motion.pull(e, loc(), 1.0, 0.3);
            }
            return true;
        }
    }
}
