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
import de.marc.arena.mutation.core.Projectiles;
import de.marc.arena.mutation.core.StatMutation;
import de.marc.arena.mutation.core.Summons;
import de.marc.arena.mutation.core.Targeting;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static de.marc.arena.api.Rarity.RARE;

/** Selten: klare Spielstil-Prägung, gute Aktive (Dash, Haken, Schild). */
public final class RareCards {

    private RareCards() {}

    public static void register(MutationRegistry r) {
        r.register(StatischeLadung::new);
        r.register(Nebelgestalt::new);
        r.register(Berserker::new);
        r.register(() -> new StatMutation("titanenblut", "Titanenblut", RARE, Material.IRON_BLOCK,
                "<gray>+6 Max. Leben, +10 % Größe und +20 % Standfestigkeit, aber <red>−5 %</red> Tempo.", "verteidigung")
                .with(StatType.MAX_HEALTH, 6).with(StatType.SIZE, 0.10).with(StatType.KNOCKBACK_RESIST, 0.2).with(StatType.MOVE_SPEED, -0.05));
        r.register(Pfeilfaenger::new);
        r.register(Sprengpfeile::new);
        r.register(Faecherschuss::new);
        r.register(Lebensband::new);
        r.register(Blutsbande::new);
        r.register(Henker::new);
        r.register(Unaufhaltsam::new);
        r.register(Zinseszins::new);
        r.register(Vergeltung::new);
        r.register(Leitwolf::new);
        r.register(() -> new StatMutation("praezision", "Präzision", RARE, Material.CROSSBOW,
                "<gray>+12 % Krit-Chance und +25 % Krit-Schaden.", "kampf", "fernkampf")
                .with(StatType.CRIT_CHANCE, 0.12).with(StatType.CRIT_DAMAGE, 0.25));
        r.register(Seelensammler::new);
        r.register(Riesentoeter::new);
        // aktiv
        r.register(Blinzeln::new);
        r.register(Fleischerhaken::new);
        r.register(Erdstoss::new);
        r.register(Arkanschild::new);
        r.register(Klingenwirbel::new);
        r.register(Frostnova::new);
        r.register(Sprengfalle::new);
        r.register(Eisenwaechter::new);
        r.register(Platztausch::new);
        r.register(Windmauer::new);
        r.register(Heilquelle::new);
        r.register(Pfeilhagel::new);
        r.register(Partnertausch::new);
    }

    // =====================================================================================
    // Passiv
    // =====================================================================================

    static final class StatischeLadung extends ArenaMutation {
        private int hits;
        StatischeLadung() {
            super("statische-ladung", "Statische Ladung", RARE, Material.LIGHTNING_ROD,
                    "<gray>Jeder <yellow>5.</yellow> Treffer entlädt einen Funken: <red>3</red> wahrer Schaden am Ziel, springt mit <red>2</red> Schaden auf einen weiteren Gegner (6 Blöcke).", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isSummon()) return;
            if (++hits % 5 != 0) {
                if (hits % 5 == 4) Fx.particle(Fx.center(owner), Particle.ELECTRIC_SPARK, 8, 0.4, 0.05);
                return;
            }
            LivingEntity v = info.victim();
            Color c = Color.fromRGB(0x9FE8FF);
            Fx.bolt(owner.getEyeLocation(), Fx.center(v), c);
            Fx.sound(v.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.6f, 1.8f);
            later(1, () -> hurtTrue(v, 3));
            for (LivingEntity p : Targeting.inRadius(enemies(), v.getLocation(), 6)) {
                if (p == v) continue;
                Fx.bolt(Fx.center(v), Fx.center(p), c);
                later(3, () -> hurt(p, 2));
                break;
            }
        }
    }

    static final class Nebelgestalt extends ArenaMutation {
        Nebelgestalt() {
            super("nebelgestalt", "Nebelgestalt", RARE, Material.GRAY_DYE,
                    "<gray>+12 % Ausweichen. Während du schleichst, bist du <white>unsichtbar</white> (Rüstung bleibt sichtbar). <red>−2</red> Max. Leben.", "verteidigung");
        }
        @Override public void onAcquire() { stat(StatType.DODGE_CHANCE, 0.12); stat(StatType.MAX_HEALTH, -2); refresh(); }
        @Override public void onTick(int tick) {
            if (owner.isSneaking()) {
                Fx.potionQuiet(owner, PotionEffectType.INVISIBILITY, 10, 0);
                if (tick % 10 == 0) Fx.particle(loc().add(0, 0.5, 0), Particle.CLOUD, 2, 0.3, 0);
            }
        }
        @Override public void onSneak(boolean sneaking) {
            if (!sneaking) owner.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
    }

    static final class Berserker extends ArenaMutation {
        private int level;
        Berserker() {
            super("berserker", "Berserker", RARE, Material.NETHERITE_SCRAP,
                    "<gray>Pro fehlenden <yellow>10 %</yellow> Leben erhältst du <red>+4 %</red> Schaden (bis +36 %).", "kampf");
        }
        @Override public void onTick(int tick) {
            int lvl = Math.max(0, Math.min(9, (int) ((1 - healthPct()) * 10)));
            if (lvl != level) {
                level = lvl;
                clearBuff("b");
                if (lvl > 0) subStat("b", StatType.DAMAGE, 0.04 * lvl);
            }
            if (level >= 5 && tick % 10 == 0) Fx.particle(loc().add(0, 1, 0), Particle.ANGRY_VILLAGER, 1, 0.3, 0);
        }
        @Override protected void roundEnd(boolean won) { level = 0; clearBuff("b"); }
    }

    static final class Pfeilfaenger extends ArenaMutation {
        Pfeilfaenger() {
            super("pfeilfaenger", "Pfeilfänger", RARE, Material.TURTLE_HELMET,
                    "<gray>Projektile verursachen <green>30 %</green> weniger Schaden an dir. <yellow>25 %</yellow> Chance, einen Pfeil zu fangen (+1 Pfeil).", "verteidigung");
        }
        @Override public void onDamaged(DamageInfo info) {
            if (!info.isProjectile()) return;
            info.multiplyDamage(0.7);
            if (info.projectile() instanceof AbstractArrow && !(info.projectile() instanceof Trident) && ctx.random().nextDouble() < 0.25) {
                owner.getInventory().addItem(new ItemStack(Material.ARROW));
                Fx.sound(loc(), Sound.ENTITY_ITEM_PICKUP, 1f, 1.2f);
            }
        }
    }

    static final class Sprengpfeile extends ArenaMutation {
        private int shots;
        private final Set<UUID> armed = new HashSet<>();
        Sprengpfeile() {
            super("sprengpfeile", "Sprengpfeile", RARE, Material.TNT,
                    "<gray>Jeder <yellow>3.</yellow> Pfeil explodiert beim Aufprall: <red>3</red> Schaden im Umkreis von 3 Blöcken (keine Blockschäden).", "fernkampf");
        }
        @Override public void onRoundStart() { armed.clear(); }
        @Override public void onShoot(Projectile p) {
            if (!(p instanceof AbstractArrow) || Projectiles.isExtra(ctx, p)) return;
            if (++shots % 3 == 0) {
                armed.add(p.getUniqueId());
                repeat(1, 2, 100, true, i -> { if (p.isValid() && armed.contains(p.getUniqueId())) Fx.particle(p.getLocation(), Particle.SMOKE, 2, 0.05, 0); });
            }
        }
        @Override public void onProjectileHit(Projectile p, Entity hit) {
            if (!armed.remove(p.getUniqueId())) return;
            Location c = p.getLocation();
            Fx.particle(c, Particle.EXPLOSION, 2, 0.3, 0);
            Fx.particle(c, Particle.FLAME, 20, 0.6, 0.05);
            Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.3f);
            for (LivingEntity e : Targeting.inRadius(enemies(), c, 3)) {
                hurt(e, 3);
                Motion.knockAway(e, c, 0.5, 0.35);
            }
            p.remove();
        }
    }

    static final class Faecherschuss extends ArenaMutation {
        Faecherschuss() {
            super("faecherschuss", "Fächerschuss", RARE, Material.BOW,
                    "<gray>Deine Pfeile werden von <yellow>2 weiteren</yellow> im Fächer begleitet (je 50 % Schaden).", "fernkampf");
        }
        @Override public void onShoot(Projectile p) {
            if (!(p instanceof AbstractArrow a) || a instanceof Trident || Projectiles.isExtra(ctx, p)) return;
            Vector v = a.getVelocity();
            double dmg = a.getDamage() * 0.5;
            for (int s : new int[]{-1, 1}) {
                Projectiles.extraArrow(ctx, owner, v.clone().rotateAroundY(Math.toRadians(8 * s)), dmg).setCritical(a.isCritical());
            }
        }
    }

    static final class Lebensband extends ArenaMutation {
        Lebensband() {
            super("lebensband", "Lebensband", RARE, Material.PINK_TULIP,
                    "<gray><green>25 %</green> des Schadens, den du verursachst, heilt deinen Verbündeten (bis 20 Blöcke).", "team", "heilung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onAttack(DamageInfo info) {
            for (Player a : Targeting.inRadius(allies(), loc(), 20)) {
                if (a.getHealth() >= Fx.maxHealth(a)) continue;
                ctx.heal(a, info.damage() * 0.25);
                Fx.particle(a.getLocation().add(0, 2, 0), Particle.HEART, 1, 0.2, 0);
            }
        }
    }

    static final class Blutsbande extends ArenaMutation {
        Blutsbande() {
            super("blutsbande", "Blutsbande", RARE, Material.CRIMSON_ROOTS,
                    "<gray>Hat dein Verbündeter mehr Leben als du, trägt er <yellow>30 %</yellow> des Schadens, den du erleidest (nie tödlich für ihn).", "team", "verteidigung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onDamaged(DamageInfo info) {
            if (info.damage() <= 0) return;
            for (Player a : allies()) {
                if (a.getHealth() <= owner.getHealth() + 2 || a.getLocation().distanceSquared(loc()) > 30 * 30) continue;
                double share = info.damage() * 0.3;
                info.setDamage(info.damage() - share);
                a.setHealth(Math.max(1, a.getHealth() - share));
                a.playHurtAnimation(0);
                Fx.line(Fx.center(owner), Fx.center(a), 0.6, l -> Fx.dust(l, Color.fromRGB(0x990033), 0.7f, 1, 0));
                return;
            }
        }
    }

    static final class Henker extends ArenaMutation {
        Henker() {
            super("henker", "Henker", RARE, Material.WITHER_SKELETON_SKULL,
                    "<gray>Nahkampftreffer <dark_red>richten</dark_red> Gegner mit höchstens <red>3</red> Leben sofort <dark_red>hin</dark_red>.", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            LivingEntity v = info.victim();
            if (!info.isMelee() || !ctx.isEnemyTarget(owner, v) || v.getHealth() > 3) return;
            info.setDamage(1000);
            info.setTrueDamage(true);
            Fx.particle(Fx.center(v), Particle.SOUL, 20, 0.3, 0.05);
            Fx.blockDust(Fx.center(v), Material.REDSTONE_BLOCK, 30, 0.4);
            Fx.sound(v.getLocation(), Sound.ENTITY_WITHER_BREAK_BLOCK, 0.7f, 1.4f);
        }
    }

    static final class Unaufhaltsam extends ArenaMutation {
        Unaufhaltsam() {
            super("unaufhaltsam", "Unaufhaltsam", RARE, Material.NETHERITE_BOOTS,
                    "<gray>Kein Rückstoß und immun gegen Verlangsamung und Blindheit. <red>−5 %</red> Tempo.", "verteidigung", "bewegung");
        }
        @Override public void onAcquire() { stat(StatType.KNOCKBACK_RESIST, 1.0); stat(StatType.MOVE_SPEED, -0.05); refresh(); }
        @Override public void onTick(int tick) {
            if (owner.hasPotionEffect(PotionEffectType.SLOWNESS)) owner.removePotionEffect(PotionEffectType.SLOWNESS);
            if (owner.hasPotionEffect(PotionEffectType.BLINDNESS)) owner.removePotionEffect(PotionEffectType.BLINDNESS);
        }
    }

    static final class Zinseszins extends ArenaMutation {
        Zinseszins() {
            super("zinseszins", "Zinseszins", RARE, Material.GOLD_BLOCK,
                    "<gray>Am Rundenende erhältst du <gold>10 %</gold> deines Golds als Zinsen (max. 100).", "gold");
        }
        @Override protected void roundEnd(boolean won) {
            int interest = Math.min(100, (int) (ctx.gold(owner) * 0.10));
            if (interest > 0) ctx.addGold(owner, interest, "Zinseszins", false);
        }
    }

    static final class Vergeltung extends ArenaMutation {
        private boolean used;
        Vergeltung() {
            super("vergeltung", "Vergeltung", RARE, Material.FIREWORK_STAR,
                    "<gray>Fällst du einmal pro Runde unter <red>50 %</red> Leben, stößt eine Schockwelle Gegner in 5 Blöcken weg: <red>3</red> Schaden.", "verteidigung", "kontrolle");
        }
        @Override public void onRoundStart() { used = false; }
        @Override public void onTick(int tick) {
            if (used || healthPct() >= 0.5) return;
            used = true;
            Location c = loc();
            for (double r = 1; r <= 5; r += 1) {
                double rr = r;
                later((long) r, () -> Fx.ring(c.clone().add(0, 0.3, 0), rr, (int) (rr * 10), l -> Fx.particle(l, Particle.SWEEP_ATTACK, 1, 0, 0)));
            }
            Fx.sound(c, Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1f, 1f);
            for (LivingEntity p : Targeting.inRadius(enemies(), c, 5)) {
                hurt(p, 3);
                Motion.knockAway(p, c, 1.4, 0.5);
            }
        }
    }

    static final class Leitwolf extends ArenaMutation {
        Leitwolf() {
            super("leitwolf", "Leitwolf", RARE, Material.WOLF_SPAWN_EGG,
                    "<gray>Zu jedem Rundenbeginn kämpft ein <yellow>Wolf</yellow> an deiner Seite (16 Leben, 3 Schaden).", "beschwoerung");
        }
        @Override public void onRoundStart() {
            whenCombat(() -> {
                Wolf w = Summons.spawn(ctx, owner, loc(), Wolf.class, "Leitwolf", 16, 3, 0, x -> {});
                Fx.sound(w.getLocation(), Sound.ENTITY_WOLF_GROWL, 1f, 0.8f);
            });
        }
    }

    static final class Seelensammler extends ArenaMutation {
        private int souls;
        Seelensammler() {
            super("seelensammler", "Seelensammler", RARE, Material.SOUL_LANTERN,
                    "<gray>Jeder Kill gibt dir <green>dauerhaft +1</green> Max. Leben (bis +8, bleibt das ganze Match).", "kampf", "verteidigung");
        }
        @Override public void onKill(Player victim) {
            if (souls >= 8) return;
            souls++;
            subStat("soul", StatType.MAX_HEALTH, 1);
            refresh();
            Fx.line(Fx.center(victim), Fx.center(owner), 0.4, l -> Fx.particle(l, Particle.SOUL, 1, 0.05, 0));
            Fx.sound(loc(), Sound.PARTICLE_SOUL_ESCAPE, 1f, 1f);
            bar("<aqua>Seelen: " + souls + "/8");
        }
    }

    static final class Riesentoeter extends ArenaMutation {
        Riesentoeter() {
            super("riesentoeter", "Riesentöter", RARE, Material.STONE_AXE,
                    "<gray><red>+3 %</red> Schaden für jeden Max.-Lebenspunkt, den das Ziel mehr hat als du (bis +30 %).", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            double diff = Fx.maxHealth(info.victim()) - maxHealth();
            if (diff > 0) info.multiplyDamage(1 + Math.min(0.3, diff * 0.03));
        }
    }

    // =====================================================================================
    // Aktiv
    // =====================================================================================

    static final class Blinzeln extends ActiveMutation {
        Blinzeln() {
            super("blinzeln", "Blinzeln", RARE, Material.PURPLE_DYE,
                    "<gray>Teleportiere dich bis zu <yellow>8 Blöcke</yellow> in Blickrichtung.", 12, "bewegung");
        }
        @Override protected boolean activate() {
            Location from = loc();
            Location to = Targeting.blinkTarget(owner, 8);
            if (to.distanceSquared(from) < 1) return fail("Kein Platz!");
            Fx.particle(from.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 40, 0.3, 0.1);
            Fx.line(from.clone().add(0, 1, 0), to.clone().add(0, 1, 0), 0.4, l -> Fx.particle(l, Particle.PORTAL, 2, 0.05, 0));
            owner.teleport(to);
            owner.setFallDistance(0);
            Fx.particle(to.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 40, 0.3, 0.1);
            Fx.sound(to, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
            return true;
        }
    }

    static final class Fleischerhaken extends ActiveMutation {
        Fleischerhaken() {
            super("fleischerhaken", "Fleischerhaken", RARE, Material.TRIPWIRE_HOOK,
                    "<gray>Wirf einen Haken (20 Blöcke): Der getroffene Gegner wird zu dir gerissen und erleidet <red>2</red> Schaden.", 16, "kontrolle");
        }
        @Override protected boolean activate() {
            Fx.sound(eye(), Sound.ENTITY_FISHING_BOBBER_THROW, 1f, 0.5f);
            Missile.fromEye(ctx, owner, 1.6).life(13).radius(0.6).item(Material.TRIPWIRE_HOOK, 0.7f)
                    .trail(l -> Fx.line(eye(), l, 0.6, x -> Fx.dust(x, Color.fromRGB(0x5A5A5A), 0.6f, 1, 0)))
                    .onHit((l, p) -> {
                        if (p == null) return;
                        hurt(p, 2);
                        Fx.sound(p.getLocation(), Sound.BLOCK_CHAIN_HIT, 1f, 0.7f);
                        Vector to = loc().toVector().subtract(p.getLocation().toVector());
                        double d = to.length();
                        p.setVelocity(Motion.clamp(to.normalize().multiply(Math.min(2.4, 0.5 + d * 0.17)).setY(0.35 + d * 0.015)));
                    }).launch();
            return true;
        }
    }

    static final class Erdstoss extends ActiveMutation {
        Erdstoss() {
            super("erdstoss", "Erdstoß", RARE, Material.COARSE_DIRT,
                    "<gray>Stampfe auf: Gegner in <yellow>5 Blöcken</yellow> werden hochgeschleudert und erleiden <red>3</red> Schaden.", 18, "kontrolle");
        }
        @Override protected boolean activate() {
            Location c = loc();
            Material ground = c.clone().add(0, -0.5, 0).getBlock().getType();
            if (ground.isAir()) ground = Material.DIRT;
            Material g = ground;
            for (double r = 0.5; r <= 5; r += 0.75) Fx.ring(c.clone().add(0, 0.1, 0), r, (int) (r * 8), l -> Fx.blockDust(l, g, 2, 0.1));
            Fx.sound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1f, 0.8f);
            for (LivingEntity p : Targeting.inRadius(enemies(), c, 5)) {
                hurt(p, 3);
                Motion.launchUp(p, 0.95);
            }
            return true;
        }
    }

    static final class Arkanschild extends ActiveMutation {
        Arkanschild() {
            super("arkanschild", "Arkanschild", RARE, Material.AMETHYST_SHARD,
                    "<gray>Ein Schild absorbiert 6 s lang bis zu <yellow>6</yellow> Schaden.", 22, "verteidigung");
        }
        @Override protected boolean activate() {
            tempAttribute(owner, Attribute.MAX_ABSORPTION, 6, AttributeModifier.Operation.ADD_NUMBER, 120);
            owner.setAbsorptionAmount(Math.max(owner.getAbsorptionAmount(), 6));
            Fx.sound(loc(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.2f);
            repeat(0, 10, 12, i -> Fx.sphere(Fx.center(owner), 1.1, 30, l -> Fx.dust(l, Color.fromRGB(0xB57EDC), 0.8f, 1, 0)));
            later(121, () -> { if (owner.getAbsorptionAmount() > 0) owner.setAbsorptionAmount(0); });
            return true;
        }
    }

    static final class Klingenwirbel extends ActiveMutation {
        Klingenwirbel() {
            super("klingenwirbel", "Klingenwirbel", RARE, Material.DIAMOND_SWORD,
                    "<gray>Wirble herum: <red>4</red> Schaden an allen Gegnern in 3,5 Blöcken.", 12, "kampf");
        }
        @Override protected boolean activate() {
            List<LivingEntity> hit = Targeting.inRadius(enemies(), loc(), 3.5);
            if (hit.isEmpty()) return noTarget();
            Location c = loc().add(0, 1, 0);
            Fx.ring(c, 2.2, 10, l -> Fx.particle(l, Particle.SWEEP_ATTACK, 1, 0, 0));
            Fx.sound(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
            owner.swingMainHand();
            for (LivingEntity p : hit) {
                hurt(p, 4);
                Motion.knockAway(p, c, 0.4, 0.2);
            }
            return true;
        }
    }

    static final class Frostnova extends ActiveMutation {
        Frostnova() {
            super("frostnova", "Frostnova", RARE, Material.PACKED_ICE,
                    "<gray>Friert alle Gegner in <yellow>5 Blöcken</yellow> für 1,5 s ein und verursacht <red>2</red> Schaden.", 22, "kontrolle");
        }
        @Override protected boolean activate() {
            List<LivingEntity> hit = Targeting.inRadius(enemies(), loc(), 5);
            if (hit.isEmpty()) return noTarget();
            Location c = loc();
            for (double r = 1; r <= 5; r += 1) Fx.ring(c.clone().add(0, 0.2, 0), r, (int) (r * 10), l -> Fx.particle(l, Particle.SNOWFLAKE, 1, 0.05, 0));
            Fx.sound(c, Sound.BLOCK_GLASS_BREAK, 1f, 0.6f);
            Fx.sound(c, Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 1f);
            for (LivingEntity p : hit) {
                hurt(p, 2);
                freeze(p, 30);
                Fx.blockDust(Fx.center(p), Material.ICE, 20, 0.4);
            }
            return true;
        }
    }

    static final class Sprengfalle extends ActiveMutation {
        private ItemDisplay mine;
        Sprengfalle() {
            super("sprengfalle", "Sprengfalle", RARE, Material.HEAVY_WEIGHTED_PRESSURE_PLATE,
                    "<gray>Lege eine Mine (max. 1, hält 30 s). Betritt sie ein Gegner: <red>5</red> Schaden und er fliegt hoch.", 20, "kontrolle");
        }
        @Override public void onRoundStart() { mine = null; }
        @Override protected boolean activate() {
            if (mine != null && mine.isValid()) mine.remove();
            Location at = Targeting.groundBelow(loc(), 4).add(0, 0.03, 0);
            at.setPitch(0);
            mine = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(Material.HEAVY_WEIGHTED_PRESSURE_PLATE));
                d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f((float) Math.toRadians(90), 1, 0, 0),
                        new Vector3f(0.8f, 0.8f, 0.8f), new AxisAngle4f()));
                d.setPersistent(false);
            });
            ctx.registerTemporary(mine);
            ItemDisplay m = mine;
            Fx.sound(at, Sound.BLOCK_STONE_PRESSURE_PLATE_CLICK_ON, 1f, 0.6f);
            repeat(20, 4, 150, true, i -> {
                if (!m.isValid()) return;
                if (i % 5 == 0) Fx.dust(at.clone().add(0, 0.15, 0), Color.RED, 0.6f, 1, 0);
                for (LivingEntity p : Targeting.inRadius(enemies(), at, 1.8)) {
                    m.remove();
                    Fx.particle(at, Particle.EXPLOSION, 3, 0.4, 0);
                    Fx.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);
                    hurt(p, 5);
                    Motion.launchUp(p, 1.0);
                    return;
                }
                if (i == 149) m.remove();
            });
            return true;
        }
    }

    static final class Eisenwaechter extends ActiveMutation {
        Eisenwaechter() {
            super("eisenwaechter", "Eisenwächter", RARE, Material.POPPY,
                    "<gray>Ruft einen <yellow>Eisengolem</yellow> für 15 s (40 Leben, 5 Schaden).", 50, "beschwoerung");
        }
        @Override protected boolean activate() {
            Location at = Targeting.blinkTarget(owner, 2);
            IronGolem g = Summons.spawn(ctx, owner, at, IronGolem.class, "Eisenwächter", 40, 5, 300, x -> x.setPlayerCreated(true));
            Fx.blockDust(g.getLocation().add(0, 1, 0), Material.IRON_BLOCK, 40, 0.6);
            Fx.sound(at, Sound.ENTITY_IRON_GOLEM_REPAIR, 1f, 0.8f);
            return true;
        }
    }

    static final class Platztausch extends ActiveMutation {
        Platztausch() {
            super("platztausch", "Platztausch", RARE, Material.CHORUS_FLOWER,
                    "<gray>Tausche den Platz mit dem anvisierten Gegner (bis 20 Blöcke).", 25, "bewegung", "chaos");
        }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 20, 8);
            if (t == null) return noTarget();
            Location a = loc(), b = t.getLocation();
            Location newA = b.clone(); newA.setYaw(a.getYaw()); newA.setPitch(a.getPitch());
            Location newB = a.clone(); newB.setYaw(b.getYaw()); newB.setPitch(b.getPitch());
            Fx.line(a.clone().add(0, 1, 0), b.clone().add(0, 1, 0), 0.4, l -> Fx.particle(l, Particle.WITCH, 1, 0.05, 0));
            owner.teleport(newA);
            t.teleport(newB);
            owner.setFallDistance(0);
            t.setFallDistance(0);
            Fx.sound(newA, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.8f);
            Fx.sound(newB, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.8f);
            tell(t, "<light_purple>" + owner.getName() + " hat mit dir den Platz getauscht!");
            return true;
        }
    }

    static final class Windmauer extends ActiveMutation {
        Windmauer() {
            super("windmauer", "Windmauer", RARE, Material.WHITE_STAINED_GLASS_PANE,
                    "<gray>Errichte für 4 s eine Wand aus Wind vor dir (5 Blöcke breit), die gegnerische Projektile verschluckt.", 22, "verteidigung", "fernkampf");
        }
        @Override protected boolean activate() {
            Vector dir = loc().getDirection().setY(0).normalize();
            Location c = loc().add(dir.clone().multiply(2));
            Vector side = new Vector(-dir.getZ(), 0, dir.getX());
            Fx.sound(c, Sound.ENTITY_BREEZE_WIND_BURST, 1f, 0.8f);
            repeat(0, 2, 40, true, i -> {
                if (i % 2 == 0) {
                    for (double s = -2.5; s <= 2.5; s += 0.5) {
                        for (double y = 0; y <= 3; y += 0.75) {
                            if (ctx.random().nextDouble() < 0.35) Fx.particle(c.clone().add(side.clone().multiply(s)).add(0, y, 0), Particle.CLOUD, 1, 0.05, 0);
                        }
                    }
                }
                BoundingBox box = BoundingBox.of(c.clone().add(side.clone().multiply(2.7)), c.clone().add(side.clone().multiply(-2.7)).add(0, 3.5, 0)).expand(0.7);
                for (Entity e : c.getWorld().getNearbyEntities(box)) {
                    if (!(e instanceof Projectile pr)) continue;
                    ProjectileSource src = pr.getShooter();
                    if (src instanceof Player sp && (sp == owner || allies().contains(sp))) continue;
                    Fx.particle(pr.getLocation(), Particle.GUST, 1, 0, 0);
                    pr.remove();
                }
            });
            return true;
        }
    }

    static final class Heilquelle extends ActiveMutation {
        Heilquelle() {
            super("heilquelle", "Heilquelle", RARE, Material.HEART_OF_THE_SEA,
                    "<gray>Erschafft für 8 s eine Quelle (Radius 3), die dich und Verbündete darin um <green>1</green> Leben pro Sekunde heilt.", 30, "heilung", "team");
        }
        @Override protected boolean activate() {
            Location c = Targeting.groundBelow(loc(), 4).add(0, 0.1, 0);
            Fx.sound(c, Sound.BLOCK_CONDUIT_ACTIVATE, 1f, 1.4f);
            repeat(0, 5, 32, true, i -> {
                Fx.ring(c, 3, 24, l -> Fx.particle(l, Particle.HAPPY_VILLAGER, 1, 0, 0));
                Fx.particle(c.clone().add(0, 0.5, 0), Particle.SPLASH, 15, 0.8, 0.1);
                if (i % 4 != 0) return;
                if (fighting() && owner.getLocation().distanceSquared(c) <= 9.5) heal(1);
                for (Player a : Targeting.inRadius(allies(), c, 3)) ctx.heal(a, 1);
            });
            return true;
        }
    }

    static final class Pfeilhagel extends ActiveMutation {
        Pfeilhagel() {
            super("pfeilhagel", "Pfeilhagel", RARE, Material.SPECTRAL_ARROW,
                    "<gray>Markiere einen Ort (30 Blöcke): Nach 1 s regnen <yellow>12 Pfeile</yellow> herab (Radius 3, je <red>2</red> Schaden).", 22, "fernkampf");
        }
        @Override protected boolean activate() {
            Location target = Targeting.lookedGround(owner, 30);
            if (target == null) return fail("Kein Zielort!");
            Fx.ring(target.clone().add(0, 0.1, 0), 3, 30, l -> Fx.dust(l, Color.YELLOW, 1f, 1, 0));
            Fx.sound(loc(), Sound.ENTITY_ARROW_SHOOT, 1f, 0.6f);
            repeat(20, 2, 12, true, i -> {
                double a = ctx.random().nextDouble() * Math.PI * 2, r = Math.sqrt(ctx.random().nextDouble()) * 3;
                Location start = target.clone().add(Math.cos(a) * r, 12, Math.sin(a) * r);
                Missile.of(ctx, owner, start, new Vector(0, -1.6, 0)).life(15).radius(0.5).item(Material.ARROW, 0.6f)
                        .trail(l -> Fx.particle(l, Particle.CRIT, 1, 0, 0))
                        .onHit((l, p) -> {
                            if (p != null) hurt(p, 2);
                            Fx.sound(l, Sound.ENTITY_ARROW_HIT, 0.5f, 1f);
                        }).launch();
            });
            return true;
        }
    }

    static final class Partnertausch extends ActiveMutation {
        Partnertausch() {
            super("partnertausch", "Partnertausch", RARE, Material.POPPED_CHORUS_FRUIT,
                    "<gray>Tausche den Platz mit deinem Verbündeten (bis 30 Blöcke). Ihr beide erhaltet 2 s lang <green>25 %</green> Schadensreduktion.", 20, "team", "bewegung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override protected boolean activate() {
            List<Player> near = Targeting.inRadius(allies(), loc(), 30);
            if (near.isEmpty()) return fail("Kein Verbündeter in Reichweite!");
            Player a = near.get(0);
            Location mine = loc(), theirs = a.getLocation();
            Location newMine = theirs.clone(); newMine.setYaw(mine.getYaw()); newMine.setPitch(mine.getPitch());
            Location newTheirs = mine.clone(); newTheirs.setYaw(theirs.getYaw()); newTheirs.setPitch(theirs.getPitch());
            Fx.line(mine.clone().add(0, 1, 0), theirs.clone().add(0, 1, 0), 0.4, l -> Fx.particle(l, Particle.PORTAL, 2, 0.05, 0));
            owner.teleport(newMine);
            a.teleport(newTheirs);
            owner.setFallDistance(0);
            a.setFallDistance(0);
            buff(StatType.DAMAGE_REDUCTION, 0.25, 40);
            ctx.stats(a).addTimed(source() + ":ally", StatType.DAMAGE_REDUCTION, 0.25, 40);
            Fx.sound(newMine, Sound.ITEM_CHORUS_FRUIT_TELEPORT, 1f, 1f);
            Fx.sound(newTheirs, Sound.ITEM_CHORUS_FRUIT_TELEPORT, 1f, 1f);
            ctx.actionBar(a, "<light_purple>" + owner.getName() + " hat mit dir den Platz getauscht!");
            return true;
        }
    }
}
