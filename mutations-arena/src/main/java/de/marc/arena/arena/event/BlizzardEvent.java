package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Eisfeld – „Blizzard“: Schneesturm (Vanilla-Schneefall, Frostrand am Bildschirm, Slowness I), währenddessen
 * stürzen Eiszapfen in Schneeflocken-Kreise.
 */
public final class BlizzardEvent extends ArenaEvent {
    private static final int WARN = 36, STORM = 140;
    private FallingSpikesEvent spikes;
    private final Set<UUID> touched = new HashSet<>();

    public BlizzardEvent(SlotInstance arena) {
        super(arena);
        present("blizzard", WARN, STORM);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.BLOCK_POWDER_SNOW_BREAK, 1f, 0.6f);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) {
            if (t % 2 == 0) for (Player p : arena.viewers()) {
                Location l = p.getLocation().add(0, 3, 0);
                p.spawnParticle(Particle.SNOWFLAKE, l, 8, 6, 2, 6, 0.02);
            }
            return true;
        }
        int s = t - WARN;
        if (s == 0) for (Player p : arena.viewers()) {
            touched.add(p.getUniqueId());
            p.setPlayerWeather(WeatherType.DOWNFALL);
            p.playSound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 0.7f, 0.5f);
        }
        if (s == 30) spikes = new FallingSpikesEvent(arena, true, false);
        if (spikes != null && !spikes.tick()) { spikes.restore(); spikes = null; }
        for (Player p : arena.fighters()) {
            // Frostrand am Bildschirm (unter der Schadensgrenze), leicht verlangsamt
            p.setFreezeTicks(Math.max(p.getFreezeTicks(), 128));
            if (s % 20 == 0) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 0, false, false, false));
        }
        if (s % 2 == 0) for (Player p : arena.viewers()) {
            Location l = p.getLocation().add(0, 2, 0);
            p.spawnParticle(Particle.SNOWFLAKE, l, 30, 7, 3, 7, 0.08);
            p.spawnParticle(Particle.WHITE_ASH, l, 20, 6, 3, 6, 0.0);
            if (s % 40 == 0) p.playSound(p.getLocation(), Sound.ENTITY_BREEZE_IDLE_AIR, 0.5f, 0.5f);
        }
        if (s >= STORM) { restore(); return false; }
        return true;
    }

    @Override
    public void restore() {
        if (spikes != null) { spikes.restore(); spikes = null; }
        for (UUID id : touched) {
            Player p = org.bukkit.Bukkit.getPlayer(id);
            if (p != null) p.setPlayerWeather(WeatherType.CLEAR);
        }
        touched.clear();
    }
}
