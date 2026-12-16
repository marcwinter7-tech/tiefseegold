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
import org.bukkit.entity.Display;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import static de.marc.arena.api.Rarity.LEGENDARY;

/** Legendär: Build-definierend und spektakulär. */
public final class LegendaryCards {

    private LegendaryCards() {}

    public static void register(MutationRegistry r) {
        r.register(Phoenixasche::new);
        r.register(LetztesGefecht::new);
        r.register(Seelenernte::new);
        r.register(Drachenblut::new);
        r.register(Sturmkrone::new);
        r.register(Schutzpatron::new);
        r.register(() -> new StatMutation("erdenkoloss", "Erdenkoloss", LEGENDARY, Material.ANCIENT_DEBRIS,
                "<gray>+40 % Größe, +10 Max. Leben, kein Rückstoß und +15 % Nahkampfschaden, aber <red>−10 %</red> Tempo.", "verteidigung", "kampf")
                .with(StatType.SIZE, 0.40).with(StatType.MAX_HEALTH, 10).with(StatType.KNOCKBACK_RESIST, 1.0)
                .with(StatType.MELEE_DAMAGE, 0.15).with(StatType.MOVE_SPEED, -0.10));
        r.register(Zeitschleife::new);
        r.register(Klingentaenzer::new);
        r.register(Goldrausch::new);
        // aktiv
        r.register(Meteor::new);
        r.register(Seelentausch::new);
        r.register(Drachenatem::new);
        r.register(Avatar::new);
        r.register(Schwertkranz::new);
        r.register(Sternenschritt::new);
        r.register(Erdbeben::new);
        r.register(Schutzfluegel::new);
        r.register(Todesurteil::new);
        r.register(RufDerWildnis::new);
    }

    // =====================================================================================
    // Passiv
    // =====================================================================================

    static final class Phoenixasche extends ArenaMutation {
        private boolean used;
        private long invulnUntil;
        Phoenixasche() {
            super("phoenixasche", "Phönixasche", LEGENDARY, Material.BLAZE_ROD,
                    "<gray>Einmal pro Runde: Bei tödlichem Schaden <gold>explodierst</gold> du in Flammen (<red>5</red> Schaden, Radius 5, Brand) und stehst mit <green>50 %</green> Leben wieder auf.", "verteidigung", "heilung");
        }
        @Override public void onRoundStart() { used = false; }
        @Override public void onDamaged(DamageInfo info) { if (System.currentTimeMillis() < invulnUntil) info.setCancelled(true); }
        @Override public boolean onLethalDamage(DamageInfo info) {
            if (used) return false;
            used = true;
            invulnUntil = System.currentTimeMillis() + 1000;
            Location c = Fx.center(owner);
            Fx.particle(c, Particle.FLAME, 120, 1.5, 0.15);
            Fx.particle(c, Particle.LAVA, 30, 1, 0);
            Fx.particle(c, Particle.EXPLOSION_EMITTER, 1, 0, 0);
            Fx.sound(c, Sound.ENTITY_BLAZE_DEATH, 1f, 0.6f);
            Fx.sound(c, Sound.ITEM_TOTEM_USE, 1f, 0.8f);
            for (LivingEntity p : Targeting.inRadius(enemies(), c, 5)) {
                hurt(p, 5);
                p.setFireTicks(Math.max(p.getFireTicks(), 80));
                Motion.knockAway(p, c, 1.1, 0.5);
            }
            later(1, () -> {
                if (!fighting()) return;
                owner.setHealth(Math.min(maxHealth(), Math.max(owner.getHealth(), maxHealth() * 0.5)));
                owner.setFireTicks(0);
                Fx.helix(loc(), 0.8, 2.5, 50, 3, l -> Fx.particle(l, Particle.FLAME, 1, 0, 0));
            });
            bar("<gold>Aus der Asche!");
            return true;
        }
    }

    static final class LetztesGefecht extends ArenaMutation {
        private boolean used;
        private long until;
        private boolean redeemed;
        private UUID executioner;
        LetztesGefecht() {
            super("letztes-gefecht", "Letztes Gefecht", LEGENDARY, Material.NETHERITE_SWORD,
                    "<gray>Einmal pro Runde: Statt zu fallen bist du <yellow>4 s</yellow> unverwundbar mit <red>+50 %</red> Schaden. Gelingt dir ein Kill, überlebst du mit 8 Leben – sonst fällst du.", "kampf");
        }
        @Override public void onRoundStart() { used = false; until = 0; }
        @Override public void onDamaged(DamageInfo info) {
            if (System.currentTimeMillis() < until) info.setCancelled(true);
        }
        @Override public boolean onLethalDamage(DamageInfo info) {
            if (used) return false;
            used = true;
            redeemed = false;
            until = System.currentTimeMillis() + 4000;
            executioner = info.attacker() != null ? info.attacker().getUniqueId() : null;
            buff(StatType.DAMAGE, 0.5, 80);
            Fx.sound(loc(), Sound.ENTITY_WITHER_SPAWN, 0.7f, 1.5f);
            bar("<dark_red><bold>LETZTES GEFECHT</bold> <gray>– hol dir einen Kill!");
            repeat(0, 4, 20, i -> Fx.helix(loc(), 0.7, 2.2, 16, 1.5, l -> Fx.dust(l, Color.fromRGB(0x660000), 1.3f, 1, 0)));
            later(80, () -> {
                until = 0;
                if (!fighting()) return;
                if (redeemed) return;
                Player killer = null;
                for (Player p : enemyPlayers()) { // Kill-Zuschreibung braucht einen Spieler
                    if (killer == null || p.getUniqueId().equals(executioner)) killer = p;
                }
                Fx.particle(Fx.center(owner), Particle.SOUL, 30, 0.4, 0.05);
                if (killer != null) ArenaMutation.deal(ctx, killer, owner, 1000, true, name());
                else owner.setHealth(1);
            });
            return true;
        }
        @Override public void onKill(Player victim) {
            if (until > System.currentTimeMillis() && !redeemed) {
                redeemed = true;
                until = System.currentTimeMillis() + 500;
                owner.setHealth(Math.min(maxHealth(), Math.max(owner.getHealth(), 8)));
                Fx.particle(Fx.center(owner), Particle.TOTEM_OF_UNDYING, 60, 0.5, 0.4);
                bar("<green>Überlebt!");
            }
        }
    }

    static final class Seelenernte extends ArenaMutation {
        private int stacks;
        Seelenernte() {
            super("seelenernte", "Seelenernte", LEGENDARY, Material.SCULK_CATALYST,
                    "<gray>Kills setzen alle Abklingzeiten zurück und geben <red>dauerhaft +5 %</red> Schaden (bis +25 %, ganzes Match). Assists verkürzen sie um 5 s.", "kampf");
        }
        @Override public void onKill(Player victim) {
            ctx.resetCooldown(owner, null);
            if (stacks < 5) {
                stacks++;
                subStat("souls", StatType.DAMAGE, 0.05);
            }
            Fx.line(Fx.center(victim), Fx.center(owner), 0.3, l -> Fx.particle(l, Particle.SCULK_SOUL, 1, 0.05, 0.01));
            Fx.sound(loc(), Sound.BLOCK_SCULK_CATALYST_BLOOM, 1f, 1f);
            bar("<dark_aqua>Seelenernte " + stacks + "/5 – Abklingzeiten zurückgesetzt!");
        }
        @Override public void onAssist(Player victim) { ctx.reduceCooldown(owner, null, 5); }
    }

    static final class Drachenblut extends ArenaMutation {
        Drachenblut() {
            super("drachenblut", "Drachenblut", LEGENDARY, Material.DRAGON_HEAD,
                    "<gray>+8 Max. Leben. <gold>Immun</gold> gegen Feuer und Lava (nicht gegen den Feuerring). Nahkampftreffer setzen Ziele 2 s in Brand.", "verteidigung", "kampf");
        }
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, 8); refresh(); }
        @Override public void onTick(int tick) {
            Fx.potionQuiet(owner, PotionEffectType.FIRE_RESISTANCE, 30, 0);
            if (tick % 20 == 0) {
                // Aura für die anderen; der Träger selbst sieht nur einen Hauch an den Füßen (sonst verdeckt sie die Sicht)
                for (Player v : owner.getWorld().getPlayers()) {
                    if (v.equals(owner)) v.spawnParticle(Particle.DRAGON_BREATH, loc().add(0, 0.15, 0), 1, 0.3, 0.05, 0.3, 0.0, 1.0f);
                    else if (v.getLocation().distanceSquared(loc()) < 48 * 48) v.spawnParticle(Particle.DRAGON_BREATH, loc().add(0, 1, 0), 2, 0.3, 0.3, 0.3, 0.01, 1.0f);
                }
            }
        }
        @Override public void onDamaged(DamageInfo info) {
            if (Checks.isFireLike(ctx, owner, info) && !Checks.outsideRing(ctx, owner)) info.setCancelled(true);
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee()) info.victim().setFireTicks(Math.max(info.victim().getFireTicks(), 40));
        }
    }

    static final class Sturmkrone extends ArenaMutation {
        Sturmkrone() {
            super("sturmkrone", "Sturmkrone", LEGENDARY, Material.GOLDEN_HELMET,
                    "<gray>Alle 3 s trifft ein <aqua>Blitz</aqua> einen zufälligen Gegner in 10 Blöcken: <red>2,5</red> wahrer Schaden.", "kampf");
        }
        @Override public void onTick(int tick) {
            if (tick % 20 == 0) Fx.ring(owner.getEyeLocation().add(0, 0.6, 0), 0.35, 8, l -> Fx.particle(l, Particle.ELECTRIC_SPARK, 1, 0, 0));
            if (tick == 0 || tick % 60 != 0) return;
            List<LivingEntity> near = Targeting.inRadius(enemies(), loc(), 10);
            if (near.isEmpty()) return;
            LivingEntity t = near.get(ctx.random().nextInt(near.size()));
            t.getWorld().strikeLightningEffect(t.getLocation());
            later(1, () -> hurtTrue(t, 2.5));
        }
    }

    static final class Schutzpatron extends ArenaMutation {
        private boolean used;
        Schutzpatron() {
            super("schutzpatron", "Schutzpatron", LEGENDARY, Material.BEACON,
                    "<gray>Fällt dein Verbündeter einmal pro Runde unter <red>20 %</red>, wird er <yellow>2 s unverwundbar</yellow> und um 6 Leben geheilt.", "team", "verteidigung", "heilung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onRoundStart() { used = false; }
        @Override public void onTick(int tick) {
            if (used) return;
            for (Player a : allies()) {
                if (Fx.healthPct(a) >= 0.2) continue;
                used = true;
                Fx.potion(a, PotionEffectType.RESISTANCE, 40, 4);
                ctx.heal(a, 6);
                a.getWorld().spawnParticle(Particle.END_ROD, a.getLocation().add(0, 1, 0), 60, 0.4, 1, 0.4, 0.05);
                Fx.sound(a.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.4f);
                ctx.actionBar(a, "<yellow>" + owner.getName() + " beschützt dich!");
                return;
            }
        }
    }

    static final class Zeitschleife extends ArenaMutation {
        private record Snap(Location loc, double health) {}
        private final Deque<Snap> history = new ArrayDeque<>();
        private boolean used;
        Zeitschleife() {
            super("zeitschleife", "Zeitschleife", LEGENDARY, Material.CLOCK,
                    "<gray>Einmal pro Runde: Bei tödlichem Schaden springst du an deinen Ort von vor <yellow>4 s</yellow> zurück – mit dem Leben von damals (mind. 6).", "verteidigung", "bewegung");
        }
        @Override public void onRoundStart() { used = false; history.clear(); }
        @Override public void onTick(int tick) {
            history.addLast(new Snap(loc(), owner.getHealth()));
            while (history.size() > 16) history.removeFirst();
            if (!used && tick % 10 == 0 && !history.isEmpty())
                Fx.dust(history.peekFirst().loc().clone().add(0, 1, 0), Color.fromRGB(0x66CCFF), 0.6f, 2, 0.2);
        }
        @Override public boolean onLethalDamage(DamageInfo info) {
            if (used || history.isEmpty()) return false;
            used = true;
            Snap s = history.peekFirst();
            Location from = loc();
            Fx.particle(from.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 60, 0.4, 0.2);
            later(1, () -> {
                if (!fighting()) return;
                Location to = s.loc().clone();
                owner.teleport(to);
                owner.setFallDistance(0);
                owner.setVelocity(new Vector());
                owner.setHealth(Math.min(maxHealth(), Math.max(6, s.health())));
                Fx.line(from.clone().add(0, 1, 0), to.clone().add(0, 1, 0), 0.4, l -> Fx.dust(l, Color.fromRGB(0x66CCFF), 1f, 1, 0));
                Fx.sound(to, Sound.BLOCK_BELL_RESONATE, 1f, 1.6f);
                Fx.sound(to, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.5f);
            });
            bar("<aqua>Zeitschleife!");
            return true;
        }
    }

    static final class Klingentaenzer extends ArenaMutation {
        Klingentaenzer() {
            super("klingentaenzer", "Klingentänzer", LEGENDARY, Material.GOLDEN_SWORD,
                    "<gray>+15 % Abklingzeit-Verkürzung. Jeder Nahkampftreffer verkürzt die Abklingzeit aller Fähigkeiten um <yellow>1 s</yellow>.", "kampf");
        }
        @Override public void onAcquire() { stat(StatType.COOLDOWN_REDUCTION, 0.15); }
        @Override public void onAttack(DamageInfo info) {
            if (info.isMelee()) {
                ctx.reduceCooldown(owner, null, 1);
                Fx.particle(Fx.center(owner), Particle.ENCHANT, 6, 0.4, 0.4);
            }
        }
    }

    static final class Goldrausch extends ArenaMutation {
        private int level = -1;
        Goldrausch() {
            super("goldrausch", "Goldrausch", LEGENDARY, Material.GOLD_BLOCK,
                    "<gray><red>+5 %</red> Schaden je 400 Gold, das du besitzt (bis +30 %). Kills bringen <gold>+75 Gold</gold>.", "gold", "kampf");
        }
        @Override public void onRoundStart() { level = -1; }
        @Override public void onTick(int tick) {
            int lvl = Math.min(6, ctx.gold(owner) / 400);
            if (lvl != level) {
                level = lvl;
                clearBuff("gold");
                if (lvl > 0) subStat("gold", StatType.DAMAGE, 0.05 * lvl);
            }
        }
        @Override public void onKill(Player victim) { ctx.addGold(owner, 75, name(), true); }
        @Override protected void roundEnd(boolean won) { clearBuff("gold"); level = -1; }
    }

    // =====================================================================================
    // Aktiv
    // =====================================================================================

    static final class Meteor extends ActiveMutation {
        Meteor() {
            super("meteor", "Meteor", LEGENDARY, Material.MAGMA_BLOCK,
                    "<gray>Rufe einen <gold>Meteor</gold> auf einen Ort (40 Blöcke). Nach 1,5 s schlägt er ein: bis zu <red>10</red> Schaden (Radius 4), schleudert hoch und setzt in Brand.", 40, "kampf", "kontrolle");
        }
        @Override protected boolean activate() {
            Location target = Targeting.lookedGround(owner, 40);
            if (target == null) return fail("Kein Zielort!");
            Fx.sound(target, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.8f);
            repeat(0, 3, 10, true, i -> Fx.ring(target.clone().add(0, 0.1, 0), 4 - i * 0.3, 40, l -> Fx.dust(l, Color.fromRGB(0xFF4500), 1.2f, 1, 0)));
            Location start = target.clone().add(6, 22, 6);
            Vector v = target.toVector().subtract(start.toVector()).multiply(1.0 / 30);
            Missile.of(ctx, owner, start, v).life(31).radius(0.1).passBlocks().item(Material.MAGMA_BLOCK, 2.2f)
                    .trail(l -> { Fx.particle(l, Particle.FLAME, 15, 0.5, 0.05); Fx.particle(l, Particle.LARGE_SMOKE, 6, 0.4, 0.02); })
                    .onEnd(this::impact).launch();
            return true;
        }
        private void impact(Location c) {
            Fx.particle(c, Particle.EXPLOSION_EMITTER, 2, 0.5, 0);
            Fx.particle(c, Particle.LAVA, 40, 2, 0);
            Fx.particle(c, Particle.FLAME, 120, 2.5, 0.15);
            Fx.blockDust(c, Material.MAGMA_BLOCK, 60, 2);
            Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
            for (LivingEntity p : Targeting.inRadius(enemies(), c, 4)) {
                double d = p.getLocation().distance(c);
                hurt(p, Math.max(4, 10 - d * 1.5));
                p.setFireTicks(Math.max(p.getFireTicks(), 80));
                Motion.knockAway(p, c, 0.8, 0.9);
            }
        }
    }

    static final class Seelentausch extends ActiveMutation {
        Seelentausch() {
            super("seelentausch", "Seelentausch", LEGENDARY, Material.SOUL_LANTERN,
                    "<gray>Tausche deinen Lebens-Anteil mit dem anvisierten Gegner (20 Blöcke). Nur, wenn er mehr Leben hat als du.", 60, "chaos", "heilung");
        }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 20, 8);
            if (t == null) return noTarget();
            double mine = healthPct(), theirs = Fx.healthPct(t);
            if (theirs <= mine + 0.05) return fail("Der Gegner hat nicht mehr Leben als du!");
            owner.setHealth(Math.max(1, Math.min(maxHealth(), theirs * maxHealth())));
            t.setHealth(Math.max(1, Math.min(Fx.maxHealth(t), mine * Fx.maxHealth(t))));
            t.playHurtAnimation(0);
            Fx.line(Fx.center(owner), Fx.center(t), 0.3, l -> Fx.particle(l, Particle.SOUL, 1, 0.05, 0.01));
            Fx.sound(loc(), Sound.PARTICLE_SOUL_ESCAPE, 2f, 0.6f);
            Fx.sound(t.getLocation(), Sound.ENTITY_WITHER_HURT, 1f, 1.2f);
            tell(t, "<dark_aqua>" + owner.getName() + " hat deine Seele getauscht!");
            return true;
        }
    }

    static final class Drachenatem extends ActiveMutation {
        Drachenatem() {
            super("drachenatem", "Drachenatem", LEGENDARY, Material.DRAGON_BREATH,
                    "<gray>Speie 3 s lang Drachenfeuer (Kegel, 7 Blöcke): <red>0,75</red> wahrer Schaden alle 0,25 s an Gegnern darin.", 35, "kampf");
        }
        @Override protected boolean activate() {
            Fx.sound(loc(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1.2f);
            buff(StatType.MOVE_SPEED, -0.3, 60);
            repeat(0, 1, 60, i -> {
                Location eye = eye();
                Vector dir = eye.getDirection();
                for (int k = 0; k < 6; k++) {
                    Vector v = dir.clone().add(new Vector(ctx.random().nextGaussian(), ctx.random().nextGaussian(), ctx.random().nextGaussian()).multiply(0.13)).normalize();
                    eye.getWorld().spawnParticle(Particle.DRAGON_BREATH, eye, 0, v.getX(), v.getY(), v.getZ(), 0.5 + ctx.random().nextDouble() * 0.3, 1.0f);
                }
                if (i % 10 == 0) Fx.sound(eye, Sound.ENTITY_ENDER_DRAGON_SHOOT, 0.6f, 1.2f);
                if (i % 5 == 0) for (LivingEntity p : Targeting.inCone(owner, enemies(), 7, 30)) hurtTrue(p, 0.75);
            });
            return true;
        }
    }

    static final class Avatar extends ActiveMutation {
        Avatar() {
            super("avatar", "Avatar", LEGENDARY, Material.NETHER_STAR,
                    "<gray>8 s lang: <gold>+50 % Größe</gold>, +30 % Schaden, kein Rückstoß und Regeneration II.", 60, "kampf", "verteidigung");
        }
        @Override protected boolean activate() {
            buff(StatType.SIZE, 0.5, 160);
            buff(StatType.DAMAGE, 0.3, 160);
            buff(StatType.KNOCKBACK_RESIST, 1, 160);
            Fx.potion(owner, PotionEffectType.REGENERATION, 160, 1);
            Fx.sound(loc(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1f, 0.6f);
            Fx.sound(loc(), Sound.ITEM_TOTEM_USE, 0.6f, 0.5f);
            repeat(0, 5, 32, i -> Fx.helix(loc(), 1.0, 3, 12, 1, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0)));
            return true;
        }
    }

    static final class Schwertkranz extends ActiveMutation {
        Schwertkranz() {
            super("schwertkranz", "Schwertkranz", LEGENDARY, Material.NETHERITE_SWORD,
                    "<gray>6 Schwerter kreisen 8 s um dich. Alle 1,2 s schießt eines auf den nächsten Gegner (15 Blöcke): <red>3</red> Schaden.", 35, "kampf", "fernkampf");
        }
        @Override protected boolean activate() {
            List<ItemDisplay> swords = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                ItemDisplay d = owner.getWorld().spawn(loc().add(0, 1.2, 0), ItemDisplay.class, x -> {
                    x.setItemStack(new ItemStack(Material.DIAMOND_SWORD));
                    x.setTeleportDuration(2);
                    x.setBillboard(Display.Billboard.FIXED);
                    x.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f((float) Math.toRadians(-135), 0, 0, 1),
                            new Vector3f(0.8f, 0.8f, 0.8f), new AxisAngle4f()));
                    x.setPersistent(false);
                });
                ctx.registerTemporary(d);
                swords.add(d);
            }
            Fx.sound(loc(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1f, 1.6f);
            repeat(0, 2, 80, true, i -> {
                if (!fighting()) { // Besitzer gefallen: Schwerter verschwinden
                    for (ItemDisplay d : swords) d.remove();
                    swords.clear();
                    return;
                }
                double base = i * 0.25;
                Location c = loc().add(0, 1.1, 0);
                int n = swords.size();
                for (int k = 0; k < n; k++) {
                    ItemDisplay d = swords.get(k);
                    if (!d.isValid()) continue;
                    double a = base + Math.PI * 2 * k / Math.max(1, n);
                    Location p = c.clone().add(Math.cos(a) * 1.4, Math.sin(a * 2) * 0.15, Math.sin(a) * 1.4);
                    p.setYaw((float) Math.toDegrees(a));
                    d.teleport(p);
                }
                if (i > 0 && i % 12 == 0 && !swords.isEmpty() && fighting()) {
                    LivingEntity t = nearest(15);
                    if (t != null) {
                        ItemDisplay d = swords.remove(swords.size() - 1);
                        Location from = d.getLocation();
                        d.remove();
                        Vector v = Fx.center(t).toVector().subtract(from.toVector()).normalize().multiply(1.6);
                        Fx.sound(from, Sound.ITEM_TRIDENT_THROW, 1f, 1.4f);
                        Missile.of(ctx, owner, from, v).life(25).radius(0.5).homing(t, 0.2).item(Material.DIAMOND_SWORD, 0.7f)
                                .trail(l -> Fx.particle(l, Particle.ENCHANTED_HIT, 2, 0.05, 0))
                                .onHit((l, p) -> { if (p != null) { hurt(p, 3); Fx.sound(l, Sound.ITEM_TRIDENT_HIT, 1f, 1.2f); } }).launch();
                    }
                }
                if (i == 79) for (ItemDisplay d : swords) d.remove();
            });
            return true;
        }
    }

    static final class Sternenschritt extends ActiveMutation {
        private int charges;
        private long windowUntil, lockedUntil;
        Sternenschritt() {
            super("sternenschritt", "Sternenschritt", LEGENDARY, Material.FIREWORK_STAR,
                    "<gray>Bis zu <yellow>3 Teleports</yellow> (je 10 Blöcke) innerhalb von 6 s. Jeder hinterlässt eine Sternexplosion: <red>3</red> Schaden (Radius 2,5).", 30, "bewegung", "kampf");
        }
        @Override public void onRoundStart() { charges = 0; windowUntil = 0; lockedUntil = 0; }
        @Override protected boolean activate() {
            long now = System.currentTimeMillis();
            if (now < lockedUntil) return fail("Sternenschritt lädt noch " + ((lockedUntil - now) / 1000 + 1) + " s.");
            if (now > windowUntil) {
                if (charges > 0) { // Fenster verstrichen, ohne alle zu nutzen
                    charges = 0;
                    lockedUntil = now + cooldownSeconds() * 1000L;
                    return fail("Sternenschritt lädt noch " + cooldownSeconds() + " s.");
                }
                charges = 3;
                windowUntil = now + 6000;
            }
            Location from = loc();
            Location to = Targeting.blinkTarget(owner, 10);
            if (to.distanceSquared(from) < 1) return fail("Kein Platz!");
            star(from);
            owner.teleport(to);
            owner.setFallDistance(0);
            Fx.line(from.clone().add(0, 1, 0), to.clone().add(0, 1, 0), 0.3, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0));
            Fx.sound(to, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);
            charges--;
            if (charges > 0) {
                later(2, () -> ctx.resetCooldown(owner, id()));
                bar("<light_purple>Sternenschritt: noch " + charges);
                later(121, () -> {
                    if (charges > 0 && System.currentTimeMillis() > windowUntil) {
                        charges = 0;
                        lockedUntil = System.currentTimeMillis() + cooldownSeconds() * 1000L;
                    }
                });
            } else {
                windowUntil = 0;
            }
            return true;
        }
        private void star(Location at) {
            Location c = at.clone().add(0, 1, 0);
            Fx.particle(c, Particle.FIREWORK, 30, 0.3, 0.15);
            Fx.sound(c, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1.4f);
            for (LivingEntity p : Targeting.inRadius(enemies(), c, 2.5)) hurt(p, 3);
        }
    }

    static final class Erdbeben extends ActiveMutation {
        Erdbeben() {
            super("erdbeben", "Erdbeben", LEGENDARY, Material.CRACKED_STONE_BRICKS,
                    "<gray>3 Bebenwellen über 3 s (Radius 8): Gegner am Boden erleiden je <red>3</red> Schaden und werden hochgeschleudert.", 40, "kontrolle", "kampf");
        }
        @Override protected boolean activate() {
            if (Targeting.inRadius(enemies(), loc(), 10).isEmpty()) return noTarget();
            repeat(0, 20, 3, i -> {
                Location c = loc();
                Fx.sound(c, Sound.ENTITY_WARDEN_EMERGE, 1f, 0.6f);
                Fx.sound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1f, 0.5f);
                for (double r = 1; r <= 8; r += 1) {
                    double rr = r;
                    later((long) r, () -> Fx.ring(c.clone().add(0, 0.1, 0), rr, (int) (rr * 9), l -> {
                        Material m = l.clone().add(0, -0.5, 0).getBlock().getType();
                        Fx.blockDust(l, m.isAir() ? Material.STONE : m, 2, 0.1);
                    }));
                }
                for (LivingEntity p : Targeting.inRadius(enemies(), c, 8)) {
                    if (!Targeting.onGround(p)) continue;
                    hurt(p, 3);
                    Motion.launchUp(p, 0.75);
                }
            });
            return true;
        }
    }

    static final class Schutzfluegel extends ActiveMutation {
        private long invulnUntil;
        Schutzfluegel() {
            super("schutzfluegel", "Schutzflügel", LEGENDARY, Material.PHANTOM_MEMBRANE,
                    "<gray>Fliege sofort zu deinem Verbündeten (bis 40 Blöcke). Ihr beide seid <yellow>3 s unverwundbar</yellow>.", 45, "team", "verteidigung", "bewegung");
        }
        @Override public boolean requiresAlly() { return true; }
        @Override public void onDamaged(DamageInfo info) { if (System.currentTimeMillis() < invulnUntil) info.setCancelled(true); }
        @Override protected boolean activate() {
            List<Player> near = Targeting.inRadius(allies(), loc(), 40);
            if (near.isEmpty()) return fail("Kein Verbündeter in Reichweite!");
            Player a = near.get(0);
            Location from = loc();
            Location to = Targeting.behind(a, 1.0);
            Fx.line(from.clone().add(0, 1, 0), to.clone().add(0, 1, 0), 0.5, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0));
            owner.teleport(to);
            owner.setFallDistance(0);
            invulnUntil = System.currentTimeMillis() + 3000;
            Fx.potion(a, PotionEffectType.RESISTANCE, 60, 4);
            Fx.sound(to, Sound.ITEM_ELYTRA_FLYING, 0.6f, 1.6f);
            Fx.sound(to, Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.8f);
            repeat(0, 5, 12, i -> {
                Fx.ring(loc().add(0, 2.2, 0), 0.4, 10, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0));
                if (ctx.isFighting(a)) Fx.ring(a.getLocation().add(0, 2.2, 0), 0.4, 10, l -> Fx.particle(l, Particle.END_ROD, 1, 0, 0));
            });
            return true;
        }
    }

    static final class Todesurteil extends ActiveMutation {
        private UUID marked;
        private double stored;
        Todesurteil() {
            super("todesurteil", "Todesurteil", LEGENDARY, Material.WITHER_ROSE,
                    "<gray>Markiere den anvisierten Gegner (20 Blöcke) für 5 s. Danach erleidet er <red>50 %</red> des Schadens, den du ihm in der Zeit zugefügt hast, erneut als wahren Schaden.", 30, "kampf");
        }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 20, 8);
            if (t == null) return noTarget();
            marked = t.getUniqueId();
            stored = 0;
            Fx.sound(t.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 1f, 1.4f);
            tell(t, "<dark_red>Du wurdest zum Tode verurteilt!");
            repeat(0, 5, 20, true, i -> {
                if (Checks.alive(t)) Fx.ring(t.getLocation().add(0, 2.3, 0), 0.5, 12, l -> Fx.dust(l, Color.fromRGB(0x220000), 1f, 1, 0));
            });
            later(100, () -> {
                double dmg = stored * 0.5;
                marked = null;
                if (!inFight(t)) return;
                Fx.particle(Fx.center(t), Particle.SOUL, 40, 0.4, 0.05);
                Fx.particle(Fx.center(t), Particle.EXPLOSION, 1, 0, 0);
                Fx.sound(t.getLocation(), Sound.ENTITY_WITHER_BREAK_BLOCK, 1f, 0.7f);
                if (dmg > 0) hurtTrue(t, dmg);
            });
            return true;
        }
        @Override public void onAttack(DamageInfo info) {
            if (info.victim().getUniqueId().equals(marked)) stored += info.damage();
        }
    }

    static final class RufDerWildnis extends ActiveMutation {
        RufDerWildnis() {
            super("ruf-der-wildnis", "Ruf der Wildnis", LEGENDARY, Material.WOLF_ARMOR,
                    "<gray>Ruft <yellow>3 Wölfe</yellow> (12 Leben, 3 Schaden) und einen <yellow>Eisengolem</yellow> (40 Leben, 5 Schaden) für 15 s.", 60, "beschwoerung");
        }
        @Override protected boolean activate() {
            Fx.sound(loc(), Sound.ITEM_GOAT_HORN_SOUND_1, 2f, 0.8f);
            for (int i = 0; i < 3; i++) {
                double a = Math.PI * 2 * i / 3;
                Location at = loc().add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5);
                if (!Targeting.free(at)) at = loc();
                Summons.spawn(ctx, owner, at, Wolf.class, "Rudelwolf", 12, 3, 300, w -> w.setAngry(true));
            }
            Location g = Targeting.blinkTarget(owner, 2);
            Summons.spawn(ctx, owner, g, IronGolem.class, "Waldhüter", 40, 5, 300, x -> x.setPlayerCreated(true));
            Fx.particle(loc().add(0, 1, 0), Particle.HAPPY_VILLAGER, 40, 1.5, 0);
            return true;
        }
    }
}
