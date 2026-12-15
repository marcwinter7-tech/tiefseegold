package de.marc.arena.mutation.core;

import de.marc.arena.api.GameContext;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Selbst simuliertes Geschoss: fliegt Tick für Tick, zeichnet eine Spur, trifft nur Gegner des
 * Besitzers und prallt an festen Blöcken ab. Unabhängig von Vanilla-Projektilen (keine
 * Wechselwirkung mit onShoot/onProjectileHit, keine Explosionen an Blöcken).
 */
public final class Missile implements Runnable {

    private final GameContext ctx;
    private final Player owner;
    private final Location pos;
    private final Vector vel;
    private double gravity;
    private double radius = 0.5;
    private int life = 60;
    private boolean pierce;
    private boolean passBlocks;
    private LivingEntity homingTarget;
    private double homing;
    private Consumer<Location> trail = l -> {};
    private BiConsumer<Location, LivingEntity> onHit = (l, p) -> {};
    private Consumer<Location> onEnd = l -> {};
    private Material displayItem;
    private float displayScale = 0.6f;
    private ItemDisplay display;
    private BukkitTask task;
    private final Set<LivingEntity> alreadyHit = new HashSet<>();
    private boolean done;

    private Missile(GameContext ctx, Player owner, Location from, Vector velocity) {
        this.ctx = ctx;
        this.owner = owner;
        this.pos = from.clone();
        this.vel = velocity.clone();
    }

    public static Missile of(GameContext ctx, Player owner, Location from, Vector velocity) {
        return new Missile(ctx, owner, from, velocity);
    }

    /** Aus dem Auge des Spielers in Blickrichtung. */
    public static Missile fromEye(GameContext ctx, Player owner, double speed) {
        Location eye = owner.getEyeLocation();
        return new Missile(ctx, owner, eye.clone().add(eye.getDirection().multiply(0.6)), eye.getDirection().normalize().multiply(speed));
    }

    public Missile gravity(double g) { this.gravity = g; return this; }
    public Missile radius(double r) { this.radius = r; return this; }
    public Missile life(int ticks) { this.life = ticks; return this; }
    /** Fliegt durch Gegner hindurch (jeden nur einmal treffen). */
    public Missile pierce() { this.pierce = true; return this; }
    /** Ignoriert Blöcke (z. B. Geister-Geschosse). */
    public Missile passBlocks() { this.passBlocks = true; return this; }
    public Missile homing(LivingEntity target, double strength) { this.homingTarget = target; this.homing = strength; return this; }
    public Missile trail(Consumer<Location> trail) { this.trail = trail; return this; }
    /** Treffer: getroffener Gegner (Spieler oder Trainingsgegner), null = Block. */
    public Missile onHit(BiConsumer<Location, LivingEntity> onHit) { this.onHit = onHit; return this; }
    /** Läuft am Ende immer (Treffer, Block oder Ablauf). */
    public Missile onEnd(Consumer<Location> onEnd) { this.onEnd = onEnd; return this; }
    public Missile item(Material item, float scale) { this.displayItem = item; this.displayScale = scale; return this; }

    public Missile launch() {
        if (displayItem != null) {
            display = pos.getWorld().spawn(pos, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(displayItem));
                d.setBillboard(Display.Billboard.CENTER);
                d.setTeleportDuration(1);
                d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                        new Vector3f(displayScale, displayScale, displayScale), new AxisAngle4f()));
                d.setPersistent(false);
            });
            ctx.registerTemporary(display);
        }
        task = ctx.schedule(this, 1, 1);
        return this;
    }

    @Override
    public void run() {
        if (done) return;
        if (!ctx.isCombatPhase() || !owner.isOnline() || life-- <= 0) { finish(); return; }
        if (homingTarget != null && homingTarget.isValid() && !homingTarget.isDead()) {
            Vector want = Fx.center(homingTarget).toVector().subtract(pos.toVector()).normalize().multiply(vel.length());
            vel.add(want.subtract(vel).multiply(homing));
        }
        vel.setY(vel.getY() - gravity);
        double len = vel.length();
        int steps = Math.max(1, (int) Math.ceil(len / 0.35));
        Vector step = vel.clone().multiply(1.0 / steps);
        for (int i = 0; i < steps; i++) {
            pos.add(step);
            if (!passBlocks && !pos.getBlock().isPassable()) {
                pos.subtract(step);
                onHit.accept(pos.clone(), null);
                finish();
                return;
            }
            for (LivingEntity enemy : ctx.enemyTargets(owner)) {
                if (alreadyHit.contains(enemy) || enemy.getWorld() != pos.getWorld()) continue;
                BoundingBox box = enemy.getBoundingBox().expand(radius);
                if (box.contains(pos.toVector())) {
                    alreadyHit.add(enemy);
                    onHit.accept(pos.clone(), enemy);
                    if (!pierce) { finish(); return; }
                }
            }
        }
        trail.accept(pos.clone());
        if (display != null && display.isValid()) display.teleport(pos);
    }

    private void finish() {
        if (done) return;
        done = true;
        if (task != null) task.cancel();
        if (display != null) display.remove();
        onEnd.accept(pos.clone());
    }

    public Location position() { return pos.clone(); }
}
