package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Säulenhalle – "Zorn der Götter": markierte Stellen, nach 2 s schlägt ein Blitz ein. */
public final class LightningEvent extends ArenaEvent {
    private static final int WARN = 48;
    private final List<Location> spots;

    public LightningEvent(SlotInstance arena) {
        super(arena);
        spots = targets(1, 2, 3.5);
        present("blitz", WARN, 12);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.35f, 0.6f);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) {
            if (t % 2 == 0) for (Location l : spots) {
                ring(l, 2.2, Particle.ELECTRIC_SPARK, 18);
                arena.particle(Particle.END_ROD, l.clone().add(0, 6 - (t % 24) * 0.25, 0), 2, 0.4, 0.2, 0.4, 0);
            }
            return true;
        }
        if (t == WARN) {
            for (Location l : spots) {
                arena.world().strikeLightningEffect(l);
                arena.particle(Particle.EXPLOSION, l.clone().add(0, 1, 0), 4, 0.6, 0.4, 0.6, 0);
                arena.particle(Particle.ELECTRIC_SPARK, l.clone().add(0, 0.5, 0), 40, 1.2, 0.6, 1.2, 0.3);
                for (Player p : arena.fighters()) {
                    if (near(p, l, 2.3, 2, 4)) {
                        p.damage(5.0);
                        knock(p, l, 0.6, 0.35);
                        p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 1.2f);
                    }
                }
            }
        }
        return t < WARN + 5;
    }
}
