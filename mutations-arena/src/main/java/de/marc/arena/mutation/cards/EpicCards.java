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
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Vex;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static de.marc.arena.api.Rarity.EPIC;

/** Episch: starke Mechaniken, die Kämpfe verändern (Klone, Zeitblase, Kettenblitze). */
public final class EpicCards {

    private EpicCards() {}

    public static void register(MutationRegistry r) {
        r.register(Kettenblitz::new);
        r.register(Unbeugsam::new);
        r.register(Spiegelschild::new);
        r.register(Blutrausch::new);
        r.register(Zeitfeld::new);
        r.register(Nekromant::new);
        r.register(() -> new StatMutation("glaskanone", "Glaskanone", EPIC, Material.GLASS,
                "<gray><red>+35 %</red> Schaden, aber <red>−6</red> Max. Leben.", "kampf")
                .with(StatType.DAMAGE, 0.35).with(StatType.MAX_HEALTH, -6));
        r.register(() -> new StatMutation("stachelpanzer", "Stachelpanzer", EPIC, Material.PRISMARINE_CRYSTALS,
                "<gray>30 % Dornen, +10 % Schadensreduktion und +2 Max. Leben.", "verteidigung")
                .with(StatType.THORNS, 0.30).with(StatType.DAMAGE_REDUCTION, 0.10).with(StatType.MAX_HEALTH, 2));
        r.register(Sturmherz::new);
        r.register(Schattenflucht::new);
        r.register(Vampirfuerst::new);
        r.register(Aufwaertshaken::new);
        r.register(MidasBeruehrung::new);
        r.register(Akrobat::new);
        // aktiv
        r.register(Zeitblase::new);
        r.register(Spiegelbilder::new);
        r.register(Feuerball::new);
        r.register(Schattensprung::new);
        r.register(Wirbelsturm::new);
        r.register(Gravitationsbrunnen::new);
        r.register(Eisgefaengnis::new);
        r.register(Sonnenlanze::new);
        r.register(Plagegeister::new);
        r.register(Stieransturm::new);
        r.register(Bastion::new);
        r.register(Seelenband::new);
    }

    // =====================================================================================
    // Passiv
    // =====================================================================================

    static final class Kettenblitz extends ArenaMutation {
        private long next;
        Kettenblitz() {
            super("kettenblitz", "Kettenblitz", EPIC, Material.COPPER_BULB,
                    "<gray>Kritische Treffer entfesseln einen <aqua>Kettenblitz</aqua>: <red>3</red> wahrer Schaden, springt auf jeden Gegner in 8 Blöcken (alle 2 s).", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            long now = System.currentTimeMillis();
            if (!info.isCritical() || info.isSummon() || now < next) return;
            next = now + 2000;
            LivingEntity first = info.victim();
            Color c = Color.fromRGB(0x7DF9FF);
            Fx.bolt(eye(), Fx.center(first), c);
            Fx.sound(first.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.8f, 1.5f);
            later(1, () -> hurtTrue(first, 3));
            LivingEntity prev = first;
            int delay = 3;
            for (LivingEntity p : Targeting.inRadius(enemies(), first.getLocation(), 8)) {
                if (p == first) continue;
                LivingEntity from = prev;
                later(delay, () -> {
                    if (!Checks.alive(p)) return;
                    Fx.bolt(Fx.center(from), Fx.center(p), c);
                    Fx.sound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.6f, 1.8f);
                    hurtTrue(p, 3);
                });
                prev = p;
                delay += 3;
            }
        }
    }

    static final class Unbeugsam extends ArenaMutation {
        private boolean used;
        private long invulnUntil;
        Unbeugsam() {
            super("unbeugsam", "Unbeugsam", EPIC, Material.TOTEM_OF_UNDYING,
                    "<gray>Einmal pro Runde überlebst du tödlichen Schaden mit 1 Leben, bist <yellow>1,5 s</yellow> unverwundbar und erhältst Tempo II.", "verteidigung");
        }
        @Override public void onRoundStart() { used = false; invulnUntil = 0; }
        @Override public void onDamaged(DamageInfo info) {
            if (System.currentTimeMillis() < invulnUntil) info.setCancelled(true);
        }
        @Override public boolean onLethalDamage(DamageInfo info) {
            if (used) return false;
            used = true;
            invulnUntil = System.currentTimeMillis() + 1500;
            Fx.potion(owner, PotionEffectType.SPEED, 60, 1);
            Fx.particle(Fx.center(owner), Particle.TOTEM_OF_UNDYING, 60, 0.5, 0.4);
            Fx.sound(loc(), Sound.ITEM_TOTEM_USE, 1f, 1.1f);
            bar("<gold>Unbeugsam!");
            return true;
        }
    }

    static final class Spiegelschild extends ArenaMutation {
        Spiegelschild() {
            super("spiegelschild", "Spiegelschild", EPIC, Material.GLASS_PANE,
                    "<gray><yellow>30 %</yellow> Chance, ein Projektil abprallen zu lassen: Es fliegt mit vollem Schaden zum Schützen zurück.", "verteidigung", "fernkampf");
        }
        @Override public void onDamaged(DamageInfo info) {
            if (!info.isProjectile()) return;
            LivingEntity shooter = info.attacker();
            if (shooter == null && info.projectile().getShooter() instanceof LivingEntity le && ctx.isEnemyTarget(owner, le)) shooter = le;
            if (shooter == null || ctx.random().nextDouble() >= 0.3) return;
            info.setCancelled(true);
            double dmg = info.damage();
            Location from = eye();
            Fx.sound(from, Sound.ITEM_SHIELD_BLOCK, 1f, 1.6f);
            Fx.particle(from, Particle.WAX_OFF, 15, 0.4, 0.5);
            Vector dir = Fx.center(shooter).toVector().subtract(from.toVector()).normalize().multiply(1.8);
            Missile.of(ctx, owner, from, dir).life(40).radius(0.5).homing(shooter, 0.25).item(Material.ARROW, 0.6f)
                    .trail(l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0))
                    .onHit((l, p) -> { if (p != null) hurt(p, dmg); }).launch();
        }
    }

    static final class Blutrausch extends ArenaMutation {
        Blutrausch() {
            super("blutrausch", "Blutrausch", EPIC, Material.CRIMSON_FUNGUS,
                    "<gray>Kills heilen dich <green>vollständig</green> und geben 6 s lang +20 % Schaden und +20 % Tempo.", "kampf", "heilung");
        }
        @Override public void onKill(Player victim) {
            heal(maxHealth());
            buff(StatType.DAMAGE, 0.20, 120);
            buff(StatType.MOVE_SPEED, 0.20, 120);
            Fx.helix(loc(), 0.8, 2.2, 40, 3, l -> Fx.dust(l, Color.fromRGB(0xB00000), 1.3f, 1, 0));
            Fx.sound(loc(), Sound.ENTITY_RAVAGER_ROAR, 0.8f, 1.4f);
        }
    }

    static final class Zeitfeld extends ArenaMutation {
        Zeitfeld() {
            super("zeitfeld", "Zeitfeld", EPIC, Material.CLOCK,
                    "<gray>Gegner im Umkreis von <yellow>6 Blöcken</yellow> um dich sind ständig verlangsamt.", "kontrolle");
        }
        @Override public void onTick(int tick) {
            for (LivingEntity p : Targeting.inRadius(enemies(), loc(), 6)) Fx.potionQuiet(p, PotionEffectType.SLOWNESS, 10, 0);
            if (tick % 10 == 0) Fx.ring(loc().add(0, 0.15, 0), 6, 36, l -> Fx.dust(l, Color.fromRGB(0xC0A0FF), 0.7f, 1, 0));
        }
    }

    static final class Nekromant extends ArenaMutation {
        private final List<Mob> minions = new ArrayList<>();
        Nekromant() {
            super("nekromant", "Nekromant", EPIC, Material.ZOMBIE_HEAD,
                    "<gray>Alle 20 s erhebt sich ein <dark_green>Zombie-Diener</dark_green> (12 Leben, 3 Schaden, max. 2). Getötete Gegner kehren als starker Diener zurück.", "beschwoerung");
        }
        @Override public void onRoundStart() { minions.clear(); }
        @Override public void onTick(int tick) {
            if (tick > 0 && tick % 400 == 0) {
                minions.removeIf(m -> !m.isValid());
                if (minions.size() < 2) raise(Targeting.blinkTarget(owner, 2), 12, 3, "Diener");
            }
        }
        @Override public void onKill(Player victim) { raise(victim.getLocation(), 20, 4, victim.getName() + "s Leiche"); }
        private void raise(Location at, double hp, double dmg, String label) {
            Fx.blockDust(at.clone().add(0, 0.2, 0), Material.SOUL_SOIL, 30, 0.5);
            Fx.particle(at.clone().add(0, 0.5, 0), Particle.SOUL, 15, 0.4, 0.05);
            Fx.sound(at, Sound.ENTITY_ZOMBIE_INFECT, 1f, 0.7f);
            Zombie z = Summons.spawn(ctx, owner, at, Zombie.class, label, hp, dmg, 0, x -> {
                x.setAdult();
                x.setShouldBurnInDay(false);
                x.getEquipment().setHelmet(new ItemStack(Material.LEATHER_HELMET));
            });
            minions.add(z);
        }
    }

    static final class Sturmherz extends ArenaMutation {
        private long readyAt;
        Sturmherz() {
            super("sturmherz", "Sturmherz", EPIC, Material.TRIDENT,
                    "<gray>Alle 8 s wird dein nächster Treffer zum <aqua>Blitzschlag</aqua>: <red>+4</red> wahrer Schaden.", "kampf");
        }
        @Override public void onRoundStart() { readyAt = 0; }
        @Override public void onTick(int tick) {
            if (System.currentTimeMillis() >= readyAt && tick % 10 == 0) Fx.particle(loc().add(0, 2.1, 0), Particle.ELECTRIC_SPARK, 4, 0.2, 0.05);
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isSummon() || System.currentTimeMillis() < readyAt) return;
            readyAt = System.currentTimeMillis() + 8000;
            LivingEntity v = info.victim();
            v.getWorld().strikeLightningEffect(v.getLocation());
            later(1, () -> hurtTrue(v, 4));
        }
    }

    static final class Schattenflucht extends ArenaMutation {
        private boolean used;
        Schattenflucht() {
            super("schattenflucht", "Schattenflucht", EPIC, Material.INK_SAC,
                    "<gray>Fällst du einmal pro Runde unter <red>30 %</red>: 3 s unsichtbar mit Tempo II, und ein <dark_gray>Schattenklon</dark_gray> kämpft 6 s für dich.", "verteidigung", "beschwoerung");
        }
        @Override public void onRoundStart() { used = false; }
        @Override public void onTick(int tick) {
            if (used || healthPct() >= 0.3) return;
            used = true;
            Fx.particle(Fx.center(owner), Particle.SQUID_INK, 40, 0.5, 0.1);
            Fx.sound(loc(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1f, 1f);
            Fx.potion(owner, PotionEffectType.INVISIBILITY, 60, 0);
            Fx.potion(owner, PotionEffectType.SPEED, 60, 1);
            Summons.clone(ctx, owner, loc(), 10, 3, 120);
        }
    }

    static final class Vampirfuerst extends ArenaMutation {
        Vampirfuerst() {
            super("vampirfuerst", "Vampirfürst", EPIC, Material.REDSTONE_BLOCK,
                    "<gray>Nahkampftreffer heilen <green>10 %</green> des Schadens. Heilung über volles Leben hinaus wird zu Absorption (max. 4).", "heilung", "kampf");
        }
        @Override public void onRoundStart() {
            tempAttribute(owner, Attribute.MAX_ABSORPTION, 4, AttributeModifier.Operation.ADD_NUMBER, 0);
        }
        @Override public void onAttack(DamageInfo info) {
            if (!info.isMelee()) return;
            double amount = info.damage() * 0.1;
            double missing = maxHealth() - owner.getHealth();
            heal(amount);
            double excess = amount - Math.max(0, missing);
            if (excess > 0) owner.setAbsorptionAmount(Math.min(Math.max(4, owner.getAbsorptionAmount()), owner.getAbsorptionAmount() + excess));
            Fx.line(Fx.center(info.victim()), Fx.center(owner), 0.5, l -> Fx.dust(l, Color.fromRGB(0x8B0000), 0.7f, 1, 0));
        }
    }

    static final class Aufwaertshaken extends ArenaMutation {
        private int hits;
        Aufwaertshaken() {
            super("aufwaertshaken", "Aufwärtshaken", EPIC, Material.PISTON,
                    "<gray>Jeder <yellow>4.</yellow> Nahkampftreffer schleudert das Ziel ca. 4 Blöcke in die Luft und verursacht <red>+2</red> Schaden.", "kontrolle", "kampf");
        }
        @Override public void onAttack(DamageInfo info) {
            if (!info.isMelee() || ++hits % 4 != 0) return;
            info.addDamage(2);
            LivingEntity v = info.victim();
            later(1, () -> Motion.launchUp(v, Motion.upFor(4)));
            Fx.particle(v.getLocation(), Particle.GUST_EMITTER_SMALL, 1, 0, 0);
            Fx.sound(v.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1f, 0.6f);
        }
    }

    static final class MidasBeruehrung extends ArenaMutation {
        MidasBeruehrung() {
            super("midas-beruehrung", "Midas' Berührung", EPIC, Material.GOLDEN_APPLE,
                    "<gray>+25 % Goldbonus. Jeder Treffer gegen Spieler bringt <gold>3 Gold</gold>, jeder Kill <gold>50 Gold</gold>.", "gold");
        }
        @Override public void onAcquire() { stat(StatType.GOLD_BONUS, 0.25); }
        @Override public void onAttack(DamageInfo info) {
            if (info.victimPlayer() != null) ctx.addGold(owner, 3, name(), false);
        }
        @Override public void onKill(Player victim) {
            ctx.addGold(owner, 50, name(), true);
            Fx.item(Fx.center(victim), Material.GOLD_INGOT, 25, 0.4, 0.2);
        }
    }

    static final class Akrobat extends ArenaMutation {
        private int jumps;
        private long last;
        Akrobat() {
            super("akrobat", "Akrobat", EPIC, Material.FEATHER,
                    "<gray>Schleiche in der Luft für bis zu <aqua>2 Zusatzsprünge</aqua>. Kein Fallschaden, +10 % Tempo.", "bewegung");
        }
        @Override public void onAcquire() { stat(StatType.MOVE_SPEED, 0.10); refresh(); }
        @Override public void onRoundStart() {
            tempAttribute(owner, Attribute.FALL_DAMAGE_MULTIPLIER, -1, AttributeModifier.Operation.ADD_SCALAR, 0);
        }
        @Override public void onTick(int tick) { if (Targeting.onGround(owner)) jumps = 0; }
        @Override public void onSneak(boolean sneaking) {
            long now = System.currentTimeMillis();
            if (!sneaking || jumps >= 2 || now - last < 250 || !Checks.airborne(owner)) return;
            jumps++;
            last = now;
            Vector v = owner.getLocation().getDirection().setY(0).normalize().multiply(0.45);
            v.setY(0.6);
            owner.setVelocity(v);
            owner.setFallDistance(0);
            Fx.ring(loc(), 0.7, 14, l -> Fx.particle(l, Particle.CLOUD, 1, 0, 0));
            Fx.sound(loc(), Sound.ENTITY_BREEZE_JUMP, 0.8f, 1.2f + jumps * 0.2f);
        }
    }

    // =====================================================================================
    // Aktiv
    // =====================================================================================

    static final class Zeitblase extends ActiveMutation {
        Zeitblase() {
            super("zeitblase", "Zeitblase", EPIC, Material.RECOVERY_COMPASS,
                    "<gray>Erzeugt 4 s eine Zeitblase (Radius 7): Gegner darin sind stark verlangsamt, gegnerische Projektile kriechen.", 35, "kontrolle");
        }
        @Override protected boolean activate() {
            Location c = loc().add(0, 1, 0);
            Fx.sound(c, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.5f);
            Fx.sound(c, Sound.BLOCK_BELL_RESONATE, 1f, 0.5f);
            repeat(0, 2, 40, true, i -> {
                if (i % 5 == 0) Fx.sphere(c, 7, 120, l -> Fx.dust(l, Color.fromRGB(0xE0D080), 1f, 1, 0));
                for (LivingEntity p : Targeting.inRadius(enemies(), c, 7)) {
                    Fx.potionQuiet(p, PotionEffectType.SLOWNESS, 6, 2);
                    Fx.potionQuiet(p, PotionEffectType.MINING_FATIGUE, 6, 1);
                }
                for (Entity e : c.getWorld().getNearbyEntities(c, 7, 7, 7)) {
                    if (!(e instanceof Projectile pr)) continue;
                    ProjectileSource src = pr.getShooter();
                    if (src instanceof Player sp && (sp == owner || allies().contains(sp))) continue;
                    if (pr.getVelocity().lengthSquared() > 0.09) pr.setVelocity(pr.getVelocity().multiply(0.6));
                }
            });
            return true;
        }
    }

    static final class Spiegelbilder extends ActiveMutation {
        Spiegelbilder() {
            super("spiegelbilder", "Spiegelbilder", EPIC, Material.TINTED_GLASS,
                    "<gray>Erschaffe <yellow>2 Spiegelbilder</yellow> (8 s, je 10 Leben, 3 Schaden) und werde 2 s unsichtbar.", 40, "beschwoerung", "chaos");
        }
        @Override protected boolean activate() {
            Location c = loc();
            Fx.particle(c.clone().add(0, 1, 0), Particle.WITCH, 40, 0.6, 0.1);
            Fx.sound(c, Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 1f, 1f);
            Vector side = c.getDirection().setY(0).normalize().rotateAroundY(Math.PI / 2).multiply(1.5);
            for (int s : new int[]{-1, 1}) {
                Location at = c.clone().add(side.clone().multiply(s));
                if (!Targeting.free(at)) at = c.clone();
                Zombie z = Summons.clone(ctx, owner, at, 10, 3, 160);
                z.setVelocity(side.clone().multiply(0.3 * s));
            }
            Fx.potion(owner, PotionEffectType.INVISIBILITY, 40, 0);
            return true;
        }
    }

    static final class Feuerball extends ActiveMutation {
        Feuerball() {
            super("feuerball", "Feuerball", EPIC, Material.SHROOMLIGHT,
                    "<gray>Schleudert einen Feuerball: Explosion mit bis zu <red>6</red> Schaden (Radius 3), Rückstoß und 3 s Brand. Keine Blockschäden.", 18, "kampf", "fernkampf");
        }
        @Override protected boolean activate() {
            Fx.sound(eye(), Sound.ENTITY_GHAST_SHOOT, 1f, 1f);
            Missile.fromEye(ctx, owner, 1.2).life(50).radius(0.7).item(Material.FIRE_CHARGE, 1.0f)
                    .trail(l -> { Fx.particle(l, Particle.FLAME, 5, 0.15, 0.02); Fx.particle(l, Particle.SMOKE, 2, 0.1, 0); })
                    .onEnd(this::boom).launch();
            return true;
        }
        private void boom(Location c) {
            Fx.particle(c, Particle.EXPLOSION_EMITTER, 1, 0, 0);
            Fx.particle(c, Particle.FLAME, 50, 1.2, 0.1);
            Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 0.9f);
            for (LivingEntity p : Targeting.inRadius(enemies(), c, 3)) {
                double d = Fx.center(p).distance(c);
                hurt(p, Math.max(3, 6 - d));
                p.setFireTicks(Math.max(p.getFireTicks(), 60));
                Motion.knockAway(p, c, 1.0, 0.5);
            }
        }
    }

    static final class Schattensprung extends ActiveMutation {
        private UUID marked;
        private long until;
        Schattensprung() {
            super("schattensprung", "Schattensprung", EPIC, Material.BLACK_CONCRETE_POWDER,
                    "<gray>Springe hinter den anvisierten Gegner (15 Blöcke). Dein nächster Treffer gegen ihn innerhalb 3 s verursacht <red>+50 %</red> Schaden.", 16, "bewegung", "kampf");
        }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 15, 10);
            if (t == null) return noTarget();
            Fx.particle(loc().add(0, 1, 0), Particle.LARGE_SMOKE, 30, 0.3, 0.05);
            Location to = Targeting.behind(t, 1.3);
            owner.teleport(to);
            owner.setFallDistance(0);
            Fx.particle(to.clone().add(0, 1, 0), Particle.SQUID_INK, 30, 0.3, 0.05);
            Fx.sound(to, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.6f);
            marked = t.getUniqueId();
            until = System.currentTimeMillis() + 3000;
            return true;
        }
        @Override public void onAttack(DamageInfo info) {
            LivingEntity v = info.victim();
            if (v.getUniqueId().equals(marked) && System.currentTimeMillis() < until) {
                marked = null;
                info.multiplyDamage(1.5);
                Fx.particle(Fx.center(v), Particle.CRIT, 30, 0.3, 0.3);
            }
        }
    }

    static final class Wirbelsturm extends ActiveMutation {
        Wirbelsturm() {
            super("wirbelsturm", "Wirbelsturm", EPIC, Material.BREEZE_ROD,
                    "<gray>Ein Tornado zieht 4 s langsam vorwärts, wirbelt Gegner hoch und verursacht <red>1</red> Schaden pro 0,5 s.", 28, "kontrolle");
        }
        @Override protected boolean activate() {
            Vector dir = loc().getDirection().setY(0).normalize().multiply(0.25);
            Location pos = loc().add(dir.clone().multiply(6));
            Fx.sound(pos, Sound.ENTITY_BREEZE_WHIRL, 1.5f, 0.6f);
            repeat(0, 2, 40, true, i -> {
                Location next = pos.clone().add(dir);
                if (Targeting.free(next)) pos.add(dir);
                for (int k = 0; k < 3; k++) {
                    double h = (i * 0.15 + k) % 4;
                    double r = 0.4 + h * 0.4;
                    double a = i * 0.9 + k * 2.1;
                    Fx.particle(pos.clone().add(Math.cos(a) * r, h, Math.sin(a) * r), Particle.CLOUD, 2, 0.05, 0);
                }
                if (i % 4 == 0) Fx.sound(pos, Sound.ENTITY_BREEZE_IDLE_AIR, 0.6f, 0.6f);
                for (LivingEntity p : Targeting.inRadius(enemies(), pos.clone().add(0, 1, 0), 2.2)) {
                    Vector v = pos.toVector().subtract(p.getLocation().toVector()).setY(0).multiply(0.15);
                    v.setY(0.35);
                    p.setVelocity(Motion.clamp(v.add(new Vector(-v.getZ(), 0, v.getX()))));
                    if (i % 5 == 0) hurt(p, 1);
                }
            });
            return true;
        }
    }

    static final class Gravitationsbrunnen extends ActiveMutation {
        Gravitationsbrunnen() {
            super("gravitationsbrunnen", "Gravitationsbrunnen", EPIC, Material.CRYING_OBSIDIAN,
                    "<gray>Öffnet am Zielort (25 Blöcke) für 3 s einen Sog (Radius 6). Am Ende <red>4</red> Schaden im Kern.", 30, "kontrolle");
        }
        @Override protected boolean activate() {
            Location target = Targeting.lookedGround(owner, 25);
            if (target == null) return fail("Kein Zielort!");
            Location c = target.add(0, 1, 0);
            Fx.sound(c, Sound.BLOCK_PORTAL_TRIGGER, 0.8f, 1.6f);
            repeat(0, 2, 30, true, i -> {
                Fx.sphere(c, 6 - (i % 10) * 0.55, 40, l -> Fx.particle(l, Particle.REVERSE_PORTAL, 1, 0, 0));
                Fx.dust(c, Color.fromRGB(0x2A0A3A), 2f, 4, 0.2);
                for (LivingEntity p : Targeting.inRadius(enemies(), c, 6)) Motion.suck(p, c, 0.22);
                if (i == 29) {
                    Fx.particle(c, Particle.EXPLOSION, 3, 0.5, 0);
                    Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.5f);
                    for (LivingEntity p : Targeting.inRadius(enemies(), c, 2.5)) hurt(p, 4);
                }
            });
            return true;
        }
    }

    static final class Eisgefaengnis extends ActiveMutation {
        Eisgefaengnis() {
            super("eisgefaengnis", "Eisgefängnis", EPIC, Material.BLUE_ICE,
                    "<gray>Sperrt den anvisierten Gegner (20 Blöcke) <yellow>2,5 s</yellow> in einen Eisblock. Er kann weder raus noch angreifen.", 30, "kontrolle");
        }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 20, 8);
            if (t == null) return noTarget();
            Location l = t.getLocation();
            Location center = l.getBlock().getLocation().add(0.5, 0, 0.5);
            center.setYaw(l.getYaw());
            center.setPitch(l.getPitch());
            t.teleport(center);
            t.setVelocity(new Vector());
            Block feet = center.getBlock();
            for (int y = -1; y <= 2; y++) {
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        boolean inner = x == 0 && z == 0 && (y == 0 || y == 1);
                        if (!inner) placeTemp(feet.getRelative(x, y, z), Material.ICE, 50);
                    }
                }
            }
            freeze(t, 50);
            Fx.sound(center, Sound.BLOCK_GLASS_PLACE, 1f, 0.5f);
            Fx.particle(center.clone().add(0, 1, 0), Particle.SNOWFLAKE, 40, 0.8, 0.02);
            later(50, () -> {
                Fx.sound(center, Sound.BLOCK_GLASS_BREAK, 1f, 0.8f);
                Fx.blockDust(center.clone().add(0, 1, 0), Material.ICE, 40, 0.8);
            });
            return true;
        }
    }

    static final class Sonnenlanze extends ActiveMutation {
        Sonnenlanze() {
            super("sonnenlanze", "Sonnenlanze", EPIC, Material.END_ROD,
                    "<gray>Lade 1 s auf (du bist verlangsamt), dann feuert ein Strahl (25 Blöcke): <red>7</red> Schaden an allen Gegnern auf der Linie.", 22, "fernkampf");
        }
        @Override protected boolean activate() {
            buff(StatType.MOVE_SPEED, -0.6, 20);
            Fx.sound(loc(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.5f);
            repeat(0, 2, 10, i -> Fx.sphere(eye().add(eye().getDirection().multiply(0.8)), 0.6 - i * 0.05, 14,
                    l -> Fx.dust(l, Color.fromRGB(0xFFE066), 0.8f, 1, 0)));
            later(20, () -> {
                if (!fighting()) return;
                Location eye = eye();
                Vector dir = eye.getDirection().normalize();
                Location end = eye.clone();
                Set<LivingEntity> hit = new HashSet<>();
                for (double d = 0; d < 25; d += 0.4) {
                    end = eye.clone().add(dir.clone().multiply(d));
                    if (!end.getBlock().isPassable()) break;
                    Fx.dust(end, Color.fromRGB(0xFFF2A8), 1.4f, 1, 0.02);
                    if (((int) (d * 10)) % 12 == 0) Fx.particle(end, Particle.END_ROD, 1, 0.05, 0.01);
                    for (LivingEntity p : enemies()) if (p.getWorld() == end.getWorld() && p.getBoundingBox().expand(0.4).contains(end.toVector())) hit.add(p);
                }
                end.getWorld().spawnParticle(Particle.FLASH, end, 1, 0, 0, 0, 0, Color.WHITE);
                Fx.sound(eye, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.8f, 1.6f);
                for (LivingEntity p : hit) hurt(p, 7);
            });
            return true;
        }
    }

    static final class Plagegeister extends ActiveMutation {
        Plagegeister() {
            super("plagegeister", "Plagegeister", EPIC, Material.IRON_SWORD,
                    "<gray>Beschwört <yellow>3 Plagegeister</yellow> (Vexe) für 10 s (je 8 Leben, 3 Schaden). Sie fliegen durch Wände.", 40, "beschwoerung");
        }
        @Override protected boolean activate() {
            if (nearest(30) == null) return noTarget();
            Fx.sound(loc(), Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1f, 1.2f);
            for (int i = 0; i < 3; i++) {
                Location at = loc().add(ctx.random().nextDouble() * 2 - 1, 2, ctx.random().nextDouble() * 2 - 1);
                Summons.spawn(ctx, owner, at, Vex.class, "Plagegeist", 8, 3, 200, v -> {
                    v.setLimitedLifetime(true);
                    v.setLimitedLifetimeTicks(220);
                    v.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_SWORD));
                });
            }
            return true;
        }
    }

    static final class Stieransturm extends ActiveMutation {
        Stieransturm() {
            super("stieransturm", "Stieransturm", EPIC, Material.IRON_HORSE_ARMOR,
                    "<gray>Stürme ca. 10 Blöcke nach vorn: Gegner auf dem Weg erleiden <red>4</red> Schaden und werden weggeschleudert.", 16, "bewegung", "kontrolle");
        }
        @Override protected boolean activate() {
            Vector dir = loc().getDirection().setY(0).normalize();
            Set<LivingEntity> hit = new HashSet<>();
            Fx.sound(loc(), Sound.ENTITY_GOAT_RAM_IMPACT, 1f, 0.8f);
            repeat(0, 1, 10, i -> {
                owner.setVelocity(dir.clone().multiply(1.1).setY(owner.getVelocity().getY() > 0 ? 0.05 : -0.1));
                Fx.particle(loc().add(0, 0.2, 0), Particle.CLOUD, 4, 0.2, 0.02);
                Fx.blockDust(loc(), Material.DIRT, 3, 0.2);
                for (LivingEntity p : Targeting.inRadius(enemies(), loc().add(0, 1, 0), 1.9)) {
                    if (!hit.add(p)) continue;
                    hurt(p, 4);
                    Vector side = new Vector(-dir.getZ(), 0, dir.getX());
                    double s = side.dot(p.getLocation().toVector().subtract(loc().toVector())) >= 0 ? 1 : -1;
                    p.setVelocity(Motion.clamp(dir.clone().multiply(1.0).add(side.multiply(0.8 * s)).setY(0.6)));
                    Fx.sound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1f, 0.7f);
                }
            });
            return true;
        }
    }

    static final class Bastion extends ActiveMutation {
        private long until;
        private double absorbed;
        Bastion() {
            super("bastion", "Bastion", EPIC, Material.OBSIDIAN,
                    "<gray>5 s lang erleidest du <green>60 %</green> weniger Schaden, bist aber 50 % langsamer. Danach entlädt sich <red>50 %</red> des abgefangenen Schadens (mind. 2) an Gegnern in 5 Blöcken.", 30, "verteidigung");
        }
        @Override protected boolean activate() {
            until = System.currentTimeMillis() + 5000;
            absorbed = 0;
            buff(StatType.MOVE_SPEED, -0.5, 100);
            buff(StatType.KNOCKBACK_RESIST, 1, 100);
            Fx.sound(loc(), Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1f, 0.7f);
            repeat(0, 5, 20, i -> Fx.ring(loc().add(0, 0.1 + (i % 4) * 0.5, 0), 1, 16, l -> Fx.dust(l, Color.fromRGB(0x3B2D5F), 1.2f, 1, 0)));
            later(100, () -> {
                if (!fighting()) return;
                double dmg = Math.max(2, absorbed * 0.5);
                Location c = loc();
                Fx.particle(c.clone().add(0, 1, 0), Particle.EXPLOSION, 4, 1, 0);
                Fx.ring(c.clone().add(0, 0.3, 0), 5, 40, l -> Fx.particle(l, Particle.SOUL_FIRE_FLAME, 1, 0, 0.02));
                Fx.sound(c, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1f, 0.8f);
                for (LivingEntity p : Targeting.inRadius(enemies(), c, 5)) {
                    hurt(p, dmg);
                    Motion.knockAway(p, c, 1, 0.4);
                }
            });
            return true;
        }
        @Override public void onDamaged(DamageInfo info) {
            if (System.currentTimeMillis() < until) {
                absorbed += info.damage() * 0.6;
                info.multiplyDamage(0.4);
            }
        }
    }

    static final class Seelenband extends ActiveMutation {
        Seelenband() {
            super("seelenband", "Seelenband", EPIC, Material.LEAD,
                    "<gray>6 s lang erhalten du und dein Verbündeter <green>30 %</green> Schadensreduktion und heilen 1 Leben pro Sekunde, solange ihr höchstens 12 Blöcke entfernt seid.", 35, "team", "heilung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override protected boolean activate() {
            List<Player> near = Targeting.inRadius(allies(), loc(), 12);
            if (near.isEmpty()) return fail("Dein Verbündeter ist zu weit weg!");
            Player ally = near.get(0);
            String src = source() + ":band";
            ctx.stats(owner).addTimed(src, StatType.DAMAGE_REDUCTION, 0.30, 120);
            ctx.stats(ally).addTimed(src, StatType.DAMAGE_REDUCTION, 0.30, 120);
            Fx.sound(loc(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.6f);
            Fx.sound(ally.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.6f);
            boolean[] broken = {false};
            repeat(0, 5, 24, i -> {
                if (broken[0]) return;
                if (!ctx.isFighting(ally) || ally.getWorld() != owner.getWorld() || ally.getLocation().distanceSquared(loc()) > 144) {
                    broken[0] = true;
                    ctx.stats(owner).removeSource(src);
                    ctx.stats(ally).removeSource(src);
                    Fx.sound(loc(), Sound.BLOCK_CHAIN_BREAK, 1f, 0.8f);
                    bar("<gray>Das Seelenband ist gerissen.");
                    return;
                }
                Fx.line(Fx.center(owner), Fx.center(ally), 0.5, l -> Fx.dust(l, Color.fromRGB(0x66FFCC), 0.8f, 1, 0));
                if (i % 4 == 0) {
                    heal(1);
                    ctx.heal(ally, 1);
                }
            });
            return true;
        }
    }
}
