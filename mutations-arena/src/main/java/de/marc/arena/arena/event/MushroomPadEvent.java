package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Pilzwald – „Sprungpilze“: riesige Pilzkappen wachsen aus dem Boden; wer drauftritt, fliegt hoch. */
public final class MushroomPadEvent extends ArenaEvent {
    private static final int WARN = 28, UP = 200;
    private final List<Location> spots;
    private final List<BlockDisplay> caps = new ArrayList<>();
    private final Map<UUID, Integer> lastJump = new HashMap<>();

    public MushroomPadEvent(SlotInstance arena) {
        super(arena);
        spots = targets(1, 2, 4.0);
        present("pilze", WARN, UP);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.ENTITY_SLIME_SQUISH, 1f, 0.6f);
    }

    @Override
    protected boolean step(int t) {
        if (spots.isEmpty()) return false;
        if (t < WARN) {
            if (t % 3 == 0) for (Location l : spots) {
                arena.particle(Particle.SPORE_BLOSSOM_AIR, l.clone().add(0, 0.3, 0), 6, 1.2, 0.2, 1.2, 0);
                ring(l, 1.6, Particle.CRIMSON_SPORE, 10);
            }
            return true;
        }
        int s = t - WARN;
        if (s == 0) for (Location l : spots) {
            BlockDisplay d = arena.world().spawn(l.clone().add(-1.5, -0.05, -1.5), BlockDisplay.class, e -> {
                e.setBlock(Bukkit.createBlockData("minecraft:red_mushroom_block"));
                e.setPersistent(false);
                e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(3f, 0.02f, 3f), new AxisAngle4f()));
            });
            arena.trackEntity(d);
            caps.add(d);
            for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_FUNGUS_PLACE, 1f, 0.6f);
        }
        if (s == 2) for (BlockDisplay d : caps) {
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(8);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(3f, 0.6f, 3f), new AxisAngle4f()));
        }
        if (s % 4 == 0) for (Location l : spots) arena.particle(Particle.SPORE_BLOSSOM_AIR, l.clone().add(0, 0.8, 0), 3, 1.2, 0.3, 1.2, 0);
        if (s > 10) for (Player p : arena.fighters()) {
            for (Location l : spots) {
                if (!near(p, l, 1.6, 0.2, 1.2) || !p.isOnGround()) continue;
                Integer last = lastJump.get(p.getUniqueId());
                if (last != null && t - last < 12) continue;
                lastJump.put(p.getUniqueId(), t);
                p.setVelocity(p.getVelocity().setY(1.55));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 10, 0, false, false, false));
                p.playSound(p.getLocation(), Sound.BLOCK_SLIME_BLOCK_FALL, 1f, 0.7f);
                p.playSound(p.getLocation(), Sound.ENTITY_SLIME_JUMP, 1f, 0.8f);
                arena.particle(Particle.CLOUD, l.clone().add(0, 0.7, 0), 10, 0.6, 0.1, 0.6, 0.05);
            }
        }
        if (s >= UP) { restore(); return false; }
        return true;
    }

    @Override
    public void restore() {
        for (BlockDisplay d : caps) if (d.isValid()) d.remove();
        caps.clear();
    }
}
