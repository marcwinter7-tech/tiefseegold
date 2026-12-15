package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Fallende Spitzen (Eiszapfen im Eisfeld, Tropfsteine in der Amethyst-Höhle): Warnkreis am Boden,
 * dann stürzt eine Block-Anzeige herab und trifft alle im Kreis.
 */
public final class FallingSpikesEvent extends ArenaEvent {
    private static final int WARN = 34, FALL = 10, HEIGHT = 14;
    private final List<Location> spots;
    private final List<BlockDisplay> displays = new ArrayList<>();
    private final BlockData spike;
    private final boolean ice;

    public FallingSpikesEvent(SlotInstance arena, boolean ice) {
        super(arena);
        this.ice = ice;
        spots = targets(1, 3, 3.0);
        spike = Bukkit.createBlockData("minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]");
        if (ice) arena.announce("<#bfefff><bold>❄ Eiszapfen stürzen herab!</bold> <gray>Raus aus den Schneekreisen!",
                Sound.BLOCK_POWDER_SNOW_BREAK, 0.6f);
        else arena.announce("<#d3a6ff><bold>💎 Die Höhlendecke bebt!</bold> <gray>Tropfsteine fallen – Kreisen ausweichen!",
                Sound.BLOCK_POINTED_DRIPSTONE_FALL, 0.6f);
    }

    @Override
    protected boolean step(int t) {
        if (t < WARN) {
            if (t % 2 == 0) for (Location l : spots) {
                ring(l, 1.6, ice ? Particle.SNOWFLAKE : Particle.WAX_OFF, 12);
                arena.particle(ice ? Particle.SNOWFLAKE : Particle.FALLING_DUST, l.clone().add(0, HEIGHT - 1, 0), 2, 0.4, 0.2, 0.4, 0,
                        ice ? null : Bukkit.createBlockData("minecraft:dripstone_block"));
            }
            if (t == WARN - FALL - 1) {
                for (Location l : spots) {
                    Location top = l.clone().add(-0.75, HEIGHT, -0.75);
                    BlockDisplay d = arena.world().spawn(top, BlockDisplay.class, e -> {
                        e.setBlock(spike);
                        e.setPersistent(false);
                        e.setTeleportDuration(FALL);
                        e.setTransformation(new Transformation(new Vector3f(0, 0, 0), new AxisAngle4f(),
                                new Vector3f(1.5f, 2.2f, 1.5f), new AxisAngle4f()));
                        if (ice) e.setGlowColorOverride(org.bukkit.Color.fromRGB(170, 230, 255));
                    });
                    arena.trackEntity(d);
                    displays.add(d);
                }
            }
            if (t == WARN - FALL + 1) {
                for (int i = 0; i < displays.size(); i++)
                    displays.get(i).teleport(spots.get(i).clone().add(-0.75, -0.6, -0.75));
            }
            return true;
        }
        if (t == WARN) {
            for (Location l : spots) {
                for (Player p : arena.viewers()) p.playSound(l, ice ? Sound.BLOCK_GLASS_BREAK : Sound.BLOCK_POINTED_DRIPSTONE_LAND, 1f, ice ? 0.8f : 0.6f);
                arena.particle(Particle.BLOCK, l.clone().add(0, 0.5, 0), 25, 0.6, 0.4, 0.6, 0,
                        Bukkit.createBlockData(ice ? "minecraft:packed_ice" : "minecraft:dripstone_block"));
                arena.particle(ice ? Particle.SNOWFLAKE : Particle.DUST_PLUME, l.clone().add(0, 0.3, 0), 12, 0.8, 0.2, 0.8, 0.05);
                for (Player p : arena.fighters()) {
                    if (near(p, l, 1.7, 1.5, 3)) {
                        p.damage(5.0);
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 1, false, true, true));
                        if (ice) p.setFreezeTicks(Math.min(p.getMaxFreezeTicks(), p.getFreezeTicks() + 80));
                    }
                }
            }
        }
        if (t == WARN + 12) restore();
        return t <= WARN + 12;
    }

    @Override
    public void restore() {
        for (BlockDisplay d : displays) if (d.isValid()) d.remove();
        displays.clear();
    }
}
