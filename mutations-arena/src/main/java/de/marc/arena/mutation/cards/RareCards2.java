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

import java.util.ArrayDeque;
import java.util.Deque;

import static de.marc.arena.api.Rarity.RARE;

/** Selten, zweiter Satz (25 Karten): eigene Mechaniken, mit denen man einen Spielstil aufbauen kann. */
public final class RareCards2 {

    private RareCards2() {}

    public static void register(MutationRegistry r) {
        r.register(Funkenschlag::new);
        r.register(Vampirzaehne::new);
        r.register(Zeitdieb::new);
        r.register(Kristallpanzer::new);
        r.register(RasendeKlingen::new);
        r.register(PerfekteParade::new);
        r.register(Flammenspur::new);
        r.register(EisernerWille::new);
        r.register(Jagdfieber::new);
        r.register(Kartensammler::new);
        r.register(Goldzahn::new);
        r.register(Scharfschuetze::new);
        r.register(Splitterpfeile::new);
        r.register(Doppelkoecher::new);
        r.register(Dornenkrone::new);
        r.register(Spiegelhaut::new);
        // aktiv
        r.register(Eissturm::new);
        r.register(Blitzwurf::new);
        r.register(Saeureregen::new);
        r.register(Kugelblitz::new);
        r.register(Phasensprung::new);
        r.register(Blutopfer::new);
        r.register(Herbeiruf::new);
        r.register(Kampfhymne::new);
        r.register(Hexenkessel::new);
    }

    static final class Funkenschlag extends ArenaMutation {
        Funkenschlag() { super("funkenschlag", "Funkenschlag", RARE, Material.FLINT_AND_STEEL, "<gray>+8 % Krit-Chance. Kritische Treffer schlagen Funken: <red>2</red> Schaden extra, auch an einem zweiten Gegner in 6 Blöcken.", "kampf"); }
        @Override public void onAcquire() { stat(StatType.CRIT_CHANCE, 0.08); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isCritical() || i.isSummon()) return;
            LivingEntity v = i.victim();
            i.addDamage(2);
            for (LivingEntity e : Targeting.inRadius(enemies(), v.getLocation(), 6)) {
                if (e == v) continue;
                Fx.bolt(Fx.center(v), Fx.center(e), Color.fromRGB(0xFFD36B));
                later(1, () -> hurt(e, 2));
                return;
            }
        }
    }

    static final class Vampirzaehne extends ArenaMutation {
        Vampirzaehne() { super("vampirzaehne", "Vampirzähne", RARE, Material.QUARTZ, "<gray>5 % Lebensraub. Unter der Hälfte deines Lebens sind es <green>16 %</green>.", "heilung"); }
        @Override public void onAcquire() { stat(StatType.LIFESTEAL, 0.05); }
        @Override public void onTick(int tick) { toggle("blut", healthPct() < 0.5, StatType.LIFESTEAL, 0.11); }
    }

    static final class Zeitdieb extends ArenaMutation {
        Zeitdieb() { super("zeitdieb", "Zeitdieb", RARE, Material.REPEATER, "<gray>Jeder volle Treffer verkürzt deine Abklingzeiten um <aqua>0,6 s</aqua>. Kills um 5 s.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (!i.isSummon()) ctx.reduceCooldown(owner, null, 0.6); }
        @Override public void onKill(Player victim) { ctx.reduceCooldown(owner, null, 5); }
    }

    static final class Kristallpanzer extends ArenaMutation {
        private long next;
        Kristallpanzer() { super("kristallpanzer", "Kristallpanzer", RARE, Material.AMETHYST_CLUSTER, "<gray>Alle <yellow>12 s</yellow> fängt ein Kristall 60 % des nächsten Treffers ab und splittert: <red>2</red> Schaden an Gegnern in 3 Blöcken.", "verteidigung"); }
        @Override public void onRoundStart() { next = 0; }
        @Override public void onTick(int tick) { if (tick % 10 == 0 && System.currentTimeMillis() >= next) Fx.particle(loc().add(0, 1, 0), Particle.WITCH, 2, 0.4, 0); }
        @Override public void onDamaged(DamageInfo i) {
            if (i.attacker() == null || System.currentTimeMillis() < next) return;
            next = System.currentTimeMillis() + 12000;
            i.multiplyDamage(0.4);
            Fx.blockDust(Fx.center(owner), Material.AMETHYST_BLOCK, 30, 0.6);
            Fx.sound(loc(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1.2f, 0.9f);
            for (LivingEntity e : Targeting.inRadius(enemies(), loc(), 3)) later(1, () -> hurt(e, 2));
        }
    }

    static final class RasendeKlingen extends ArenaMutation {
        private int stacks;
        private long last;
        RasendeKlingen() { super("rasende-klingen", "Rasende Klingen", RARE, Material.STONE_SWORD, "<gray>Jeder Nahkampftreffer innerhalb von 3 s macht 5 % mehr Schaden als der davor (max. 30 %).", "kampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isMelee()) return;
            long now = System.currentTimeMillis();
            stacks = now - last > 3000 ? 0 : Math.min(6, stacks + 1);
            last = now;
            i.multiplyDamage(1 + 0.05 * stacks);
            if (stacks == 6) Fx.particle(Fx.center(i.victim()), Particle.SWEEP_ATTACK, 2, 0.4, 0);
        }
    }

    static final class PerfekteParade extends ArenaMutation {
        private long sneakAt, next;
        PerfekteParade() { super("perfekte-parade", "Perfekte Parade", RARE, Material.IRON_TRAPDOOR, "<gray>Schleichst du höchstens <yellow>0,6 s</yellow> vor einem Treffer los, blockst du 80 % und stößt den Angreifer weg (alle 4 s).", "verteidigung"); }
        @Override public void onSneak(boolean s) { if (s) sneakAt = System.currentTimeMillis(); }
        @Override public void onDamaged(DamageInfo i) {
            long now = System.currentTimeMillis();
            if (i.attacker() == null || !owner.isSneaking() || now - sneakAt > 600 || now < next) return;
            next = now + 4000;
            i.multiplyDamage(0.2);
            Player a = i.attacker();
            if (i.isMelee()) later(1, () -> Motion.knockAway(a, loc(), 0.9, 0.35));
            Fx.sound(loc(), Sound.ITEM_SHIELD_BLOCK, 1.2f, 0.8f);
            Fx.particle(eye().add(eye().getDirection()), Particle.CRIT, 25, 0.3, 0.3);
            bar("<yellow><bold>Perfekte Parade!");
        }
    }

    static final class Flammenspur extends ArenaMutation {
        private final Deque<Location> trail = new ArrayDeque<>();
        Flammenspur() { super("flammenspur", "Flammenspur", RARE, Material.CAMPFIRE, "<gray>Beim Sprinten hinterlässt du 3 s lang Flammen. Gegner darin erleiden <red>1,2</red> Schaden pro halber Sekunde.", "kampf", "bewegung"); }
        @Override public void onRoundStart() { trail.clear(); }
        @Override public void onTick(int tick) {
            if (owner.isSprinting() && Targeting.onGround(owner)) trail.addLast(loc().add(0, 0.15, 0));
            else trail.addLast(null_());
            while (trail.size() > 12) trail.removeFirst();
            for (Location l : trail) if (l.getY() > -1000) Fx.particle(l, Particle.FLAME, 2, 0.2, 0.01);
            if (tick % 10 != 0) return;
            for (LivingEntity e : enemies())
                for (Location l : trail)
                    if (l.getWorld() == e.getWorld() && l.distanceSquared(e.getLocation()) < 1.4) { hurt(e, 1.2); e.setFireTicks(Math.max(e.getFireTicks(), 20)); break; }
        }
        private Location null_() { return new Location(world(), 0, -9999, 0); }
    }

    static final class EisernerWille extends ArenaMutation {
        private long next;
        EisernerWille() { super("eiserner-wille", "Eiserner Wille", RARE, Material.IRON_BOOTS, "<gray>Unter 40 % Leben schüttelst du alle schlechten Effekte ab und nimmst 4 s lang <green>30 %</green> weniger Schaden (alle 25 s).", "verteidigung"); }
        @Override public void onRoundStart() { next = 0; }
        @Override public void onTick(int tick) {
            if (healthPct() >= 0.4 || System.currentTimeMillis() < next) return;
            next = System.currentTimeMillis() + 25000;
            for (PotionEffectType t : new PotionEffectType[]{PotionEffectType.SLOWNESS, PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.BLINDNESS, PotionEffectType.WEAKNESS}) owner.removePotionEffect(t);
            owner.setFireTicks(0);
            buff(StatType.DAMAGE_REDUCTION, 0.30, 80);
            Fx.sound(loc(), Sound.BLOCK_ANVIL_LAND, 0.7f, 0.8f);
            bar("<white><bold>Eiserner Wille!");
        }
    }

    static final class Jagdfieber extends ArenaMutation {
        private int kills;
        Jagdfieber() { super("jagdfieber", "Jagdfieber", RARE, Material.CHEST_MINECART, "<gray>Jeder Kill und jeder Assist gibt dir <red>dauerhaft +2 %</red> Schaden (max. +20 %).", "kampf"); }
        private void up() { if (kills >= 10) return; kills++; stat(StatType.DAMAGE, 0.02); bar("<red>Jagdfieber <white>+" + kills * 2 + " % Schaden"); }
        @Override public void onKill(Player victim) { up(); }
        @Override public void onAssist(Player victim) { up(); }
    }

    static final class Kartensammler extends ArenaMutation {
        Kartensammler() { super("kartensammler", "Kartensammler", RARE, Material.BOOKSHELF, "<gray>Für jede deiner Mutationen: +2 % Schaden und +0,5 Max. Leben.", "kampf", "verteidigung"); }
        @Override public void onRoundStart() {
            int n = ctx.mutations(owner).size();
            clearBuff("karten");
            subStat("karten", StatType.DAMAGE, 0.02 * n);
            subStat("karten", StatType.MAX_HEALTH, 0.5 * n);
            refresh();
            owner.setHealth(maxHealth());
        }
    }

    static final class Goldzahn extends ArenaMutation {
        Goldzahn() { super("goldzahn", "Goldzahn", RARE, Material.LIGHT_WEIGHTED_PRESSURE_PLATE, "<gray>Pro <gold>300 Gold</gold> auf dem Konto machst du 2 % mehr Schaden (max. 16 %).", "gold", "kampf"); }
        @Override public void onAttack(DamageInfo i) { i.multiplyDamage(1 + Math.min(0.16, 0.02 * (ctx.gold(owner) / 300))); }
    }

    static final class Scharfschuetze extends ArenaMutation {
        Scharfschuetze() { super("scharfschuetze", "Scharfschütze", RARE, Material.CROSSBOW, "<gray>Projektile machen pro Block Entfernung <red>1,2 %</red> mehr Schaden (max. 36 %).", "fernkampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile() && i.victim().getWorld() == world()) i.multiplyDamage(1 + Math.min(0.36, 0.012 * i.victim().getLocation().distance(loc()))); }
    }

    static final class Splitterpfeile extends ArenaMutation {
        Splitterpfeile() { super("splitterpfeile", "Splitterpfeile", RARE, Material.POINTED_DRIPSTONE, "<gray>Projektiltreffer zersplittern: <red>1,5</red> Schaden am Ziel und an allen Gegnern in 4 Blöcken.", "fernkampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isProjectile()) return;
            Location c = Fx.center(i.victim());
            Fx.item(c, Material.FLINT, 14, 0.3, 0.2);
            Fx.sound(c, Sound.BLOCK_POINTED_DRIPSTONE_BREAK, 1f, 1.3f);
            for (LivingEntity e : Targeting.inRadius(enemies(), c, 4)) later(1, () -> { if (inFight(e)) hurt(e, 1.5); });
        }
    }

    static final class Doppelkoecher extends ArenaMutation {
        Doppelkoecher() { super("doppelkoecher", "Doppelköcher", RARE, Material.FLETCHING_TABLE, "<gray>40 % Chance, dass kurz nach deinem Pfeil ein zweiter mit 60 % Schaden folgt.", "fernkampf"); }
        @Override public void onShoot(Projectile p) {
            if (!(p instanceof AbstractArrow a) || a instanceof Trident || Projectiles.isExtra(ctx, p) || ctx.random().nextDouble() >= 0.4) return;
            double speed = a.getVelocity().length(), dmg = a.getDamage() * 0.6;
            later(3, () -> { if (fighting()) { Projectiles.extraArrow(ctx, owner, eye().getDirection().multiply(speed), dmg); Fx.sound(loc(), Sound.ENTITY_ARROW_SHOOT, 0.8f, 1.4f); } });
        }
    }

    static final class Dornenkrone extends ArenaMutation {
        Dornenkrone() { super("dornenkrone", "Dornenkrone", RARE, Material.CACTUS_FLOWER, "<gray>Harte Treffer (ab 4 Schaden) werfen <red>30 %</red> ihres Schadens auf den Angreifer zurück.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) {
            Player a = i.attacker();
            if (a == null || i.isAbility() || i.damage() < 4) return;
            double d = i.damage() * 0.3;
            later(1, () -> { if (inFight(a)) { hurt(a, d); Fx.particle(Fx.center(a), Particle.DAMAGE_INDICATOR, 4, 0.3, 0.1); } });
        }
    }

    static final class Spiegelhaut extends ArenaMutation {
        Spiegelhaut() { super("spiegelhaut", "Spiegelhaut", RARE, Material.GLASS_PANE, "<gray><yellow>12 %</yellow> Chance, einen Treffer komplett abzuwehren und zur Hälfte zurückzuwerfen.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) {
            Player a = i.attacker();
            if (a == null || i.isAbility() || ctx.random().nextDouble() >= 0.12) return;
            double d = i.damage() * 0.5;
            i.setCancelled(true);
            Fx.sound(loc(), Sound.BLOCK_GLASS_BREAK, 1f, 1.3f);
            Fx.sphere(Fx.center(owner), 1, 30, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0));
            later(1, () -> { if (inFight(a)) hurt(a, d); });
        }
    }

    static final class Eissturm extends ActiveMutation {
        Eissturm() { super("eissturm", "Eissturm", RARE, Material.PACKED_ICE, "<gray>4 s lang tobt ein Eissturm um dich (Radius 5): <red>1</red> Schaden pro halber Sekunde und Verlangsamung.", 26, "kontrolle", "kampf"); }
        @Override protected boolean activate() {
            Fx.sound(loc(), Sound.ITEM_ELYTRA_FLYING, 0.5f, 1.8f);
            repeat(1, 5, 16, i -> {
                for (int k = 0; k < 18; k++) {
                    double a = k * Math.PI / 9 + i * 0.5, rr = 1.5 + (k % 4) * 1.1;
                    Fx.particle(loc().add(Math.cos(a) * rr, 0.4 + (k % 3) * 0.7, Math.sin(a) * rr), Particle.SNOWFLAKE, 1, 0.1, 0.02);
                }
                if (i % 2 != 0) return;
                for (LivingEntity e : Targeting.inRadius(enemies(), loc(), 5)) { hurt(e, 1); Fx.potion(e, PotionEffectType.SLOWNESS, 20, 0); }
            });
            return true;
        }
    }

    static final class Blitzwurf extends ActiveMutation {
        Blitzwurf() { super("blitzwurf", "Blitzwurf", RARE, Material.LIGHTNING_ROD, "<gray>Schleudert einen Blitz, der dem Gegner nachfliegt: <red>6</red> Schaden.", 15, "fernkampf"); }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 28, 25);
            if (t == null) return noTarget();
            Fx.sound(eye(), Sound.ITEM_TRIDENT_THROW, 1f, 1.4f);
            Missile.fromEye(ctx, owner, 1.1).life(50).radius(0.7).homing(t, 0.25)
                    .trail(l -> { Fx.particle(l, Particle.ELECTRIC_SPARK, 6, 0.1, 0.05); Fx.dust(l, Color.fromRGB(0xFFF07A), 1.3f, 2, 0.05); })
                    .onHit((l, p) -> {
                        Fx.particle(l, Particle.ELECTRIC_SPARK, 40, 0.4, 0.3);
                        Fx.sound(l, Sound.ITEM_TRIDENT_THUNDER, 0.5f, 1.6f);
                        if (p != null) hurt(p, 6);
                    }).launch();
            return true;
        }
    }

    static final class Saeureregen extends ActiveMutation {
        Saeureregen() { super("saeureregen", "Säureregen", RARE, Material.LIME_DYE, "<gray>4 s lang regnet Säure auf den anvisierten Ort (Radius 4): <red>1,2</red> Schaden pro halber Sekunde, keine Heilung darin.", 24, "kontrolle"); }
        @Override protected boolean activate() {
            Location c = Targeting.lookedGround(owner, 22);
            if (c == null) return noTarget();
            Fx.sound(c, Sound.WEATHER_RAIN, 1f, 0.6f);
            repeat(5, 5, 16, true, i -> {
                for (int k = 0; k < 14; k++) {
                    double a = ctx.random().nextDouble() * Math.PI * 2, r = Math.sqrt(ctx.random().nextDouble()) * 4;
                    Location l = c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    Fx.dust(l.clone().add(0, 0.2 + ctx.random().nextDouble() * 3, 0), Color.fromRGB(0x9BE22D), 1.1f, 1, 0);
                }
                if (i % 2 != 0) return;
                for (LivingEntity e : Targeting.inRadius(enemies(), c, 4)) { hurt(e, 1.2); if (e instanceof Player p) ctx.blockHealing(p, 15); }
            });
            return true;
        }
    }

    static final class Kugelblitz extends ActiveMutation {
        Kugelblitz() { super("kugelblitz", "Kugelblitz", RARE, Material.SEA_LANTERN, "<gray>Ein langsamer Kugelblitz schwebt 5 s auf den nächsten Gegner zu und macht in 3 Blöcken <red>1,5</red> Schaden pro halber Sekunde.", 24, "fernkampf"); }
        @Override protected boolean activate() {
            if (nearest(24) == null) return noTarget();
            Location at = eye().add(eye().getDirection().multiply(1.5));
            repeat(1, 2, 50, true, i -> {
                LivingEntity t = nearest(30);
                if (t != null) {
                    Vector v = Fx.center(t).toVector().subtract(at.toVector());
                    if (v.lengthSquared() > 0.3) at.add(v.normalize().multiply(0.36));
                }
                Fx.sphere(at, 0.5, 12, l -> Fx.dust(l, Color.fromRGB(0x9FE8FF), 1.2f, 1, 0));
                Fx.particle(at, Particle.ELECTRIC_SPARK, 4, 0.4, 0.1);
                if (i % 5 != 0) return;
                Fx.sound(at, Sound.BLOCK_BEACON_AMBIENT, 0.6f, 2f);
                for (LivingEntity e : Targeting.inRadius(enemies(), at, 3)) { hurt(e, 1.5); Fx.bolt(at.clone(), Fx.center(e), Color.fromRGB(0x9FE8FF)); }
            });
            return true;
        }
    }

    static final class Phasensprung extends ActiveMutation {
        Phasensprung() { super("phasensprung", "Phasensprung", RARE, Material.ENDER_PEARL, "<gray>Teleportiert dich <aqua>6 Blöcke</aqua> in Blickrichtung. An deinem alten Platz explodiert es: <red>4</red> Schaden in 3 Blöcken.", 16, "bewegung"); }
        @Override protected boolean activate() {
            Location from = loc(), to = Targeting.blinkTarget(owner, 6);
            if (to == null) return fail("Kein Platz!");
            owner.teleport(to);
            owner.setFallDistance(0);
            Fx.sound(to, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.3f);
            Fx.particle(from.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 50, 0.4, 0.1);
            later(8, () -> {
                Fx.particle(from.clone().add(0, 1, 0), Particle.EXPLOSION, 2, 0.3, 0);
                Fx.sound(from, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.5f);
                for (LivingEntity e : Targeting.inRadius(enemies(), from, 3)) hurt(e, 4);
            });
            return true;
        }
    }

    static final class Blutopfer extends ActiveMutation {
        Blutopfer() { super("blutopfer", "Blutopfer", RARE, Material.REDSTONE_ORE, "<gray>Opfere <red>4 Leben</red> und mach 6 s lang <red>28 %</red> mehr Schaden.", 20, "kampf"); }
        @Override protected boolean activate() {
            if (owner.getHealth() <= 5) return fail("Zu wenig Leben!");
            owner.setHealth(owner.getHealth() - 4);
            owner.playHurtAnimation(0);
            buff(StatType.DAMAGE, 0.28, 120);
            Fx.dust(Fx.center(owner), Color.fromRGB(0xC00010), 1.6f, 40, 0.5);
            Fx.sound(loc(), Sound.ENTITY_WITHER_HURT, 0.6f, 1.2f);
            return true;
        }
    }

    static final class Herbeiruf extends ActiveMutation {
        Herbeiruf() { super("herbeiruf", "Herbeiruf", RARE, Material.LEAD, "<gray>Holt deinen Verbündeten zu dir und heilt ihn um <green>5</green> Leben.", 26, "team", "heilung"); }
        @Override public boolean requiresAlly() { return true; }
        @Override protected boolean activate() {
            if (allies().isEmpty()) return fail("Kein Verbündeter im Kampf!");
            Player a = allies().get(0);
            Fx.particle(a.getLocation().add(0, 1, 0), Particle.PORTAL, 40, 0.4, 0.5);
            a.teleport(loc());
            a.setFallDistance(0);
            ctx.heal(a, 5);
            ctx.actionBar(a, "<light_purple>" + owner.getName() + " hat dich gerufen!");
            Fx.sound(loc(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.6f);
            return true;
        }
    }

    static final class Kampfhymne extends ActiveMutation {
        Kampfhymne() { super("kampfhymne", "Kampfhymne", RARE, Material.MUSIC_DISC_CAT, "<gray>7 s lang machen du und dein Verbündeter <red>+14 %</red> Schaden und seid 10 % schneller.", 28, "team", "kampf"); }
        @Override public boolean requiresAlly() { return true; }
        @Override protected boolean activate() {
            java.util.List<Player> all = new java.util.ArrayList<>(allies());
            all.add(owner);
            for (Player p : all) {
                ctx.stats(p).addTimed(source() + ":hymne", StatType.DAMAGE, 0.14, 140);
                ctx.stats(p).addTimed(source() + ":hymne2", StatType.MOVE_SPEED, 0.10, 140);
                ctx.refreshStats(p);
                ctx.schedule(() -> ctx.refreshStats(p), 142, 0);
                Fx.particle(p.getLocation().add(0, 2, 0), Particle.NOTE, 10, 0.5, 1);
            }
            for (int k = 0; k < 4; k++) { float pitch = (float) Math.pow(2, new int[]{0, 4, 7, 12}[k] / 12.0); later(1 + k * 3, () -> Fx.sound(loc(), Sound.BLOCK_NOTE_BLOCK_BELL, 1f, pitch)); }
            return true;
        }
    }

    static final class Hexenkessel extends ActiveMutation {
        Hexenkessel() { super("hexenkessel", "Hexenkessel", RARE, Material.CAULDRON, "<gray>Trinke einen zufälligen Trank: 6 Leben, 25 % Schaden, 35 % Tempo, 30 % Schutz oder 3 s Unsichtbarkeit (Werte 6 s).", 16, "chaos"); }
        @Override protected boolean activate() {
            Fx.sound(loc(), Sound.BLOCK_BREWING_STAND_BREW, 1.2f, 1f);
            Fx.particle(Fx.center(owner), Particle.WITCH, 30, 0.5, 0.1);
            switch (ctx.random().nextInt(5)) {
                case 0 -> { heal(6); bar("<green>Heiltrank! <white>+6 Leben"); }
                case 1 -> { buff("d", StatType.DAMAGE, 0.25, 120); bar("<red>Stärketrank! <white>+25 % Schaden"); }
                case 2 -> { buff("s", StatType.MOVE_SPEED, 0.35, 120); bar("<aqua>Flinktrank! <white>+35 % Tempo"); }
                case 3 -> { buff("r", StatType.DAMAGE_REDUCTION, 0.30, 120); bar("<gold>Schutztrank! <white>30 % weniger Schaden"); }
                default -> { Fx.potion(owner, PotionEffectType.INVISIBILITY, 60, 0); bar("<gray>Unsichtbarkeitstrank!"); }
            }
            return true;
        }
    }
}
