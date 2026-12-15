package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/** Pilzwald – "Sporenwolken": an markierten Stellen pufft eine giftige Wolke aus (kurz Gift I). */
public final class SporeEvent extends ArenaEvent {
    private static final int WARN = 40;
    private final List<Location> spots;

    public SporeEvent(SlotInstance arena) {
        super(arena);
        spots = targets(1, 1, 4.0);
        arena.announce("<#c58bff><bold>🍄 Die Pilze stoßen Sporen aus!</bold> <gray>Haltet Abstand zu den Wolken!",
                Sound.BLOCK_FUNGUS_BREAK, 0.5f);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) {
            if (t % 3 == 0) for (Location l : spots) {
                ring(l, 2.6, Particle.SPORE_BLOSSOM_AIR, 10);
                arena.particle(Particle.FALLING_SPORE_BLOSSOM, l.clone().add(0, 3, 0), 3, 1.2, 0.5, 1.2, 0);
            }
            return true;
        }
        if (t == WARN) {
            for (Location l : spots) {
                AreaEffectCloud cloud = arena.world().spawn(l.clone().add(0, 0.2, 0), AreaEffectCloud.class, e -> {
                    e.setRadius(2.6f);
                    e.setRadiusPerTick(-0.004f);
                    e.setDuration(110);
                    e.setWaitTime(0);
                    e.setReapplicationDelay(20);
                    e.setColor(Color.fromRGB(150, 90, 200));
                    e.addCustomEffect(new PotionEffect(PotionEffectType.POISON, 50, 0), true);
                    e.setPersistent(false);
                });
                arena.trackEntity(cloud);
                arena.particle(Particle.SPORE_BLOSSOM_AIR, l.clone().add(0, 1, 0), 40, 1.5, 0.8, 1.5, 0);
                arena.world().playSound(l, Sound.ENTITY_PUFFER_FISH_BLOW_UP, 1f, 0.5f);
            }
        }
        return t < WARN + 2;
    }
}
