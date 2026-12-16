package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Labyrinth – „Nachtschatten“: 8 s Darkness (pulsierend), Glühwürmchen zeigen die Gänge. */
public final class NightEvent extends ArenaEvent {
    private static final int WARN = 32, DARK = 160;

    public NightEvent(SlotInstance arena) {
        super(arena);
        present("nacht", WARN, DARK);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, 1f, 0.8f);
    }

    @Override
    protected boolean step(int t) {
        if (t == WARN) for (Player p : arena.fighters()) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, DARK + 20, 0, false, false, true));
            p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 0.7f, 0.8f);
        }
        if (t >= WARN && t % 4 == 0) for (Player p : arena.viewers()) {
            Location l = p.getLocation().add(0, 1, 0);
            p.spawnParticle(Particle.FIREFLY, l, 6, 6, 2, 6, 0);
        }
        if (t >= WARN && (t - WARN) % 60 == 30) for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, 0.6f, 0.7f);
        return t < WARN + DARK;
    }
}
