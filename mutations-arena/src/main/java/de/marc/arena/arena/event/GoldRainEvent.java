package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Arena-Laune „Goldregen“: echte Goldnugget-Items fallen; Berühren gibt +10 Gold (max. 150 pro Spieler). */
public final class GoldRainEvent extends ArenaEvent {
    private static final int WARN = 24, RAIN = 200, PER = 10, MAX = 150;
    private final List<Item> nuggets = new ArrayList<>();
    private final Map<UUID, Integer> got = new HashMap<>();

    public GoldRainEvent(SlotInstance arena) {
        super(arena);
        present("goldregen", WARN, RAIN);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) return true;
        int s = t - WARN;
        if (s < RAIN && s % 4 == 0) {
            Location l = arena.randomPointInRing();
            if (l != null) {
                Location sky = ground(l).add(0, 12, 0);
                Item it = arena.world().dropItem(sky, new ItemStack(Material.GOLD_NUGGET), e -> {
                    e.setCanPlayerPickup(false);
                    e.setCanMobPickup(false);
                    e.setPersistent(false);
                    e.setUnlimitedLifetime(true);
                    e.setGlowing(true);
                });
                arena.trackEntity(it);
                nuggets.add(it);
            }
        }
        if (s % 3 == 0) for (Item it : nuggets) if (it.isValid() && it.isOnGround())
            arena.particle(Particle.DUST, it.getLocation().add(0, 0.3, 0), 1, 0.1, 0.1, 0.1, 0, new Particle.DustOptions(Color.fromRGB(255, 214, 90), 0.8f));
        for (Iterator<Item> i = nuggets.iterator(); i.hasNext(); ) {
            Item it = i.next();
            if (!it.isValid()) { i.remove(); continue; }
            for (Player p : arena.fighters()) {
                if (p.getLocation().distanceSquared(it.getLocation()) > 1.6) continue;
                int have = got.getOrDefault(p.getUniqueId(), 0);
                if (have >= MAX) continue;
                int g = host.giveGold(p, PER, "Goldregen");
                got.put(p.getUniqueId(), have + Math.max(g, PER));
                p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f + arena.random.nextFloat() * 0.4f);
                arena.particle(Particle.WAX_ON, it.getLocation().add(0, 0.3, 0), 6, 0.2, 0.2, 0.2, 0.5);
                it.remove();
                i.remove();
                break;
            }
        }
        if (s >= RAIN + 40) { restore(); return false; }
        return true;
    }

    @Override
    public void restore() {
        for (Item it : nuggets) if (it.isValid()) it.remove();
        nuggets.clear();
    }
}
