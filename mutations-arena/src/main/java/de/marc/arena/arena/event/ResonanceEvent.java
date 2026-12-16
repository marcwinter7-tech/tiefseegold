package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Amethyst-Höhle – "Kristallresonanz": die Kristalle schwingen, alle Kämpfer leuchten 8 s lang durch Wände. */
public final class ResonanceEvent extends ArenaEvent {
    private static final int WARN = 30;

    public ResonanceEvent(SlotInstance arena) {
        super(arena);
        present("resonanz", WARN, 160);
    }

    @Override
    protected boolean step(int t) {
        if (t % 4 == 0) {
            for (int[] m : arena.built().marker("crystal")) {
                if (arena.random.nextInt(3) != 0) continue;
                Location l = arena.rel(m[0] + 0.5, m[1] + 0.5, m[2] + 0.5);
                arena.particle(Particle.END_ROD, l, 1, 0.3, 0.3, 0.3, 0.02);
            }
        }
        if (t % 10 == 0 && t <= WARN) for (Player p : arena.viewers())
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.5f + t / 40f);
        if (t == WARN) {
            for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.4f);
            for (Player p : arena.fighters())
                p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 160, 0, false, false, true));
        }
        if (t > WARN && t < WARN + 160 && t % 3 == 0) {
            // Kristallwellen: wachsende Ringe aus Leucht-Partikeln um die Mitte
            double r = ((t - WARN) % 40) * 0.6;
            Location c = arena.center().add(0, 1.2, 0);
            ring(ground(c).add(0, 0.6, 0), r, Particle.WAX_OFF, Math.max(12, (int) (r * 5)));
        }
        return t < WARN + 160;
    }
}
