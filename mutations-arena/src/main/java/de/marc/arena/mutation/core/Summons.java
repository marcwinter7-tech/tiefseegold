package de.marc.arena.mutation.core;

import de.marc.arena.api.GameContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Bee;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.function.Consumer;

/**
 * Beschwörungen: spawnen, beim Kern registrieren, Werte setzen, regelmäßig den nächsten Gegner
 * anvisieren und nach Ablauf mit Rauch verschwinden.
 */
public final class Summons {

    private Summons() {}

    /**
     * @param lifetimeTicks <= 0 = bis Rundenende
     * @param health        Max-Leben der Kreatur
     * @param damage        Angriffsschaden (<= 0 = Standard lassen)
     */
    public static <T extends Mob> T spawn(GameContext ctx, Player owner, Location at, Class<T> type, String label,
                                          double health, double damage, int lifetimeTicks, Consumer<T> setup) {
        T mob = at.getWorld().spawn(at, type, m -> {
            m.setPersistent(false);
            m.setRemoveWhenFarAway(false);
            m.setCanPickupItems(false);
            m.customName(Component.text(label, NamedTextColor.GRAY).append(Component.text(" (" + owner.getName() + ")", NamedTextColor.DARK_GRAY)));
            m.setCustomNameVisible(true);
            setAttr(m, Attribute.MAX_HEALTH, health);
            m.setHealth(Math.min(health, maxOf(m)));
            if (damage > 0) setAttr(m, Attribute.ATTACK_DAMAGE, damage);
            setAttr(m, Attribute.FOLLOW_RANGE, 32);
            // „von Spielern gebaute“ Golems greifen grundsätzlich keine Spieler an
            if (m instanceof org.bukkit.entity.IronGolem g) {
                g.setPlayerCreated(false);
                setAttr(g, Attribute.MOVEMENT_SPEED, 0.33); // Standard 0.25 holt niemanden ein
            }
            if (setup != null) setup.accept(m);
        });
        ctx.registerSummon(mob, owner);
        Fx.particle(at.clone().add(0, 0.5, 0), Particle.POOF, 12, 0.4, 0.02);
        hunt(ctx, owner, mob);
        if (lifetimeTicks > 0) {
            ctx.schedule(() -> {
                if (mob.isValid()) {
                    Fx.particle(mob.getLocation().add(0, 0.5, 0), Particle.LARGE_SMOKE, 15, 0.3, 0.02);
                    mob.remove();
                }
            }, lifetimeTicks, 0);
        }
        return mob;
    }

    /** Ziel jede Sekunde aktualisieren: nächster lebender Gegner des Besitzers. */
    public static void hunt(GameContext ctx, Player owner, Mob mob) {
        final BukkitTask[] t = new BukkitTask[1];
        t[0] = ctx.schedule(() -> {
            if (!mob.isValid() || mob.isDead()) { t[0].cancel(); return; }
            LivingEntity current = mob.getTarget();
            boolean ok = current != null && current.isValid() && !current.isDead() && ctx.isEnemyTarget(owner, current)
                    && (!(current instanceof Player p) || ctx.isFighting(p))
                    && current.getWorld() == mob.getWorld() && current.getLocation().distanceSquared(mob.getLocation()) < 30 * 30;
            if (!ok) {
                LivingEntity best = null;
                double bestD = Double.MAX_VALUE;
                for (LivingEntity p : ctx.enemyTargets(owner)) {
                    if (p == mob || p.getWorld() != mob.getWorld()) continue;
                    double d = p.getLocation().distanceSquared(mob.getLocation());
                    if (d < bestD) { bestD = d; best = p; }
                }
                mob.setTarget(best);
                if (mob instanceof Wolf w) w.setAngry(best != null);
                if (mob instanceof Bee b) b.setAnger(best != null ? 400 : 0);
            }
            if (mob instanceof Bee b) b.setHasStung(false);
        }, 1, 20);
    }

    /** Kampf-Klon: Zombie mit Kopf und Rüstung/Waffe des Besitzers. */
    public static Zombie clone(GameContext ctx, Player owner, Location at, double health, double damage, int lifetimeTicks) {
        return spawn(ctx, owner, at, Zombie.class, owner.getName(), health, damage, lifetimeTicks, z -> {
            z.setAdult();
            z.setShouldBurnInDay(false);
            z.customName(Component.text(owner.getName(), NamedTextColor.WHITE));
            EntityEquipment eq = z.getEquipment();
            EntityEquipment src = owner.getEquipment();
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (head.getItemMeta() instanceof SkullMeta meta) {
                meta.setOwningPlayer(owner);
                head.setItemMeta(meta);
            }
            eq.setHelmet(head);
            eq.setChestplate(copy(src.getChestplate()));
            eq.setLeggings(copy(src.getLeggings()));
            eq.setBoots(copy(src.getBoots()));
            ItemStack hand = src.getItemInMainHand();
            eq.setItemInMainHand(Motion.isSword(hand) || Motion.isAxe(hand) ? hand.clone() : new ItemStack(Material.IRON_SWORD));
            eq.setHelmetDropChance(0);
            eq.setChestplateDropChance(0);
            eq.setLeggingsDropChance(0);
            eq.setBootsDropChance(0);
            eq.setItemInMainHandDropChance(0);
            setAttr(z, Attribute.MOVEMENT_SPEED, 0.3);
            setAttr(z, Attribute.SPAWN_REINFORCEMENTS, 0);
        });
    }

    private static ItemStack copy(ItemStack item) { return item == null ? null : item.clone(); }

    public static void setAttr(LivingEntity e, Attribute attribute, double value) {
        AttributeInstance inst = e.getAttribute(attribute);
        if (inst != null) inst.setBaseValue(value);
    }

    private static double maxOf(LivingEntity e) {
        AttributeInstance inst = e.getAttribute(Attribute.MAX_HEALTH);
        return inst == null ? 20 : inst.getValue();
    }
}
