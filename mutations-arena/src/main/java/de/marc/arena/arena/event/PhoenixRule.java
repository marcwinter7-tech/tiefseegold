package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Die Lava im Krater hebt und senkt sich (gleiche Uhr wie der Lavasee im Film, tools/spezial2/karten/phoenixhorst.js) und verschluckt
 * dabei den äußeren Nestrand und die Mitte der Brücken. Wer als Erster fällt, kommt einmal je Runde aus der Asche zurück.
 */
final class PhoenixRule implements MapRule {
    private static final double LOOP = 44.4;
    private final SlotInstance arena;
    private boolean used;

    PhoenixRule(SlotInstance arena) { this.arena = arena; }

    /** Höhe der Lava über y = 0. */
    private double level() {
        double t = 20 + arena.scene().calmTick() / 20.0;
        return -8 + 8.55 * Math.pow((1 - Math.cos(t * 2 * Math.PI / LOOP)) / 2, 1.3);
    }

    @Override
    public void tick(int age) {
        if (arena.scene() == null || age % 10 != 0) return;
        double l = level();
        if (age % 20 == 0) for (int i = 0; i < 5; i++) {
            double a = arena.random.nextDouble() * Math.PI * 2, r = 28 + arena.random.nextDouble() * 12;
            arena.particle(Particle.LAVA, arena.rel(Math.cos(a) * r, l + .3, Math.sin(a) * r), 1, 0, 0, 0, 0);
        }
        for (Player p : arena.fighters()) {
            double x = p.getLocation().getX() - arena.rel(0, 0, 0).getX(), z = p.getLocation().getZ() - arena.rel(0, 0, 0).getZ(), y = p.getLocation().getY() - arena.rel(0, 0, 0).getY();
            if (y > l - .1 || x * x + z * z < 24 * 24 || arena.shielded(p)) continue;
            p.damage(3);
            p.setFireTicks(Math.max(p.getFireTicks(), 50));
            // die Lava drückt nach oben und zum Nest, damit man wieder herauskommt
            p.setVelocity(new Vector(-x, 0, -z).normalize().multiply(.28).setY(.52));
            p.setFallDistance(0);
            p.playSound(p.getLocation(), Sound.ENTITY_GENERIC_BURN, .8f, .9f);
            p.sendActionBar(Component.text("Die Lava steigt! Zurück ins Nest!", TextColor.color(0xFF8A2A)));
        }
    }

    @Override
    public boolean rescue(Player p) {
        if (used) return false;
        used = true;
        arena.startNow(new PhoenixEvent.Rebirth(arena, p));
        return true;
    }
}
