package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Arena-Laune „Blutmond“: Nacht mit Mondphase 4 – das Pack ersetzt den (sonst unsichtbaren) Neumond durch einen
 * Blutmond. 15 s: +25 % Schaden, 15 % Lebensraub (Flag "blutmond", ausgewertet im Kampfsystem).
 */
public final class BloodMoonEvent extends ArenaEvent {
    private static final int WARN = 28, MOON = 300;
    /** Tag 4 (Mondphase 4 = Neumond -> Blutmond-Textur) um Mitternacht. */
    private static final long BLOOD_TIME = 4 * 24000L + 18000L;
    private final Map<UUID, long[]> before = new HashMap<>();

    public BloodMoonEvent(SlotInstance arena) {
        super(arena);
        present("blutmond", WARN, MOON);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.BLOCK_TRIAL_SPAWNER_OMINOUS_ACTIVATE, 1f, 0.7f);
    }

    @Override
    protected boolean step(int t) {
        if (t == WARN) {
            arena.setFlag("blutmond", true);
            for (Player p : arena.viewers()) {
                before.put(p.getUniqueId(), new long[]{p.getPlayerTimeOffset(), p.isPlayerTimeRelative() ? 1 : 0});
                p.setPlayerTime(BLOOD_TIME, false);
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.35f, 0.8f);
            }
        }
        if (t >= WARN && t % 3 == 0) for (Player p : arena.viewers()) {
            Location l = p.getLocation().add(0, 4, 0);
            p.spawnParticle(Particle.DUST, l, 10, 8, 3, 8, 0, new Particle.DustOptions(Color.fromRGB(140, 10, 20), 1.2f));
            if (!before.containsKey(p.getUniqueId())) {
                before.put(p.getUniqueId(), new long[]{p.getPlayerTimeOffset(), p.isPlayerTimeRelative() ? 1 : 0});
                p.setPlayerTime(BLOOD_TIME, false);
            }
        }
        if (t >= WARN + MOON) { restore(); return false; }
        return true;
    }

    @Override
    public void restore() {
        arena.setFlag("blutmond", false);
        for (Map.Entry<UUID, long[]> e : before.entrySet()) {
            Player p = org.bukkit.Bukkit.getPlayer(e.getKey());
            if (p == null) continue;
            if (e.getValue()[0] == 0 && e.getValue()[1] == 1) p.resetPlayerTime();
            else p.setPlayerTime(e.getValue()[0], e.getValue()[1] == 1);
        }
        before.clear();
    }
}
