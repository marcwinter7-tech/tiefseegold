package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Kippstadt: Am Ende klappen die Straßen am Rand hoch statt eines Feuerrings; die grünen Bahnen vorn stoßen einen vom Gleis. */
final class TiltRule implements MapRule {
    /** Ab hier richtet sich das Pflaster auf (kurz bevor der Ring kleiner wird). */
    private static final int START = 35 * 20 - 60, RISE = 90, SEGMENTS = 56, ROWS = 3, STEP = 10;
    private static final Material[] STONE = {Material.STONE_BRICKS, Material.POLISHED_ANDESITE, Material.BRICKS, Material.COBBLESTONE, Material.MUD_BRICKS, Material.SMOOTH_SANDSTONE};

    private final SlotInstance arena;
    private final List<BlockDisplay> tiles = new ArrayList<>();
    private final Map<UUID, Integer> bumped = new HashMap<>();
    private boolean flipped;

    TiltRule(SlotInstance arena) { this.arena = arena; }

    @Override
    public void tick(int age) {
        if (arena.scene() == null) return;
        tram(age);
        if (age < START) return;
        if (tiles.isEmpty()) lay();
        boolean over = arena.scene().flipped(), jump = over != flipped;
        flipped = over;
        double r = arena.ringRadius();
        for (int i = 0; i < tiles.size(); i++) if (jump || (age + i / ROWS) % STEP == 0) place(tiles.get(i), i / ROWS, i % ROWS, r, age, jump ? 0 : STEP);
        if (age % 40 == 0) { Location l = arena.rel(Math.cos(age) * r, over ? arena.scene().stageUp() + 1 : 1, Math.sin(age) * r); for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_GRINDSTONE_USE, .8f, .5f); }
    }

    private void lay() {
        for (int i = 0; i < SEGMENTS * ROWS; i++) {
            Material m = STONE[Math.floorMod(i * 7 + i / 5, STONE.length)];
            BlockDisplay d = arena.world().spawn(arena.rel(0, 0, 0), BlockDisplay.class, e -> { e.setBlock(m.createBlockData()); e.setPersistent(false); e.setViewRange(8); e.setBrightness(new org.bukkit.entity.Display.Brightness(13, 0)); });
            arena.trackEntity(d);
            tiles.add(d);
        }
    }

    /** Eine Platte: Scharnier am Ringrand, liegt zuerst flach und steht am Ende fast senkrecht. */
    private void place(BlockDisplay d, int seg, int row, double r, int age, int dur) {
        double u = Math.max(0, Math.min(1, (age - START - seg % 4 * 6) / (double) RISE)), up = u * u * (3 - 2 * u) * 1.32 + Math.sin(age * .05 + seg) * .03 * u, a = seg * Math.PI * 2 / SEGMENTS, w = 2 * Math.PI * (r + .6) / SEGMENTS;
        Quaternionf q = new Quaternionf().rotateY((float) (Math.PI / 2 - a)).rotateX((float) -up);
        // im Klapp-Koordinatensystem: x quer, y nach oben (Dicke), z nach außen
        Vector3f t = new Vector3f((float) (-w / 2), -.32f, (float) (row * w)).rotate(q);
        double c = Math.cos(a) * (r + .3), s = Math.sin(a) * (r + .3);
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(dur);
        d.setTransformation(new Transformation(t.add((float) c, (float) (.02 + (flipped ? arena.scene().stageUp() : 0)), (float) s), q, new Vector3f((float) w * 1.01f, .34f, (float) w), new Quaternionf()));
    }

    private void tram(int age) {
        if (arena.scene().flipped()) return;
        for (int i = 0; i < 3; i++) {
            Vector[] c = arena.scene().spot("grebahn", "ruhe", arena.scene().calmTick() / 20.0, i);
            if (c == null || c[0].getY() > 3) continue;
            Location o = arena.rel(c[0].getX(), c[0].getY(), c[0].getZ());
            for (Player p : arena.fighters()) {
                Vector v = p.getLocation().toVector().subtract(o.toVector());
                if (Math.abs(v.getX()) > 6.2 || Math.abs(v.getZ()) > 2.4 || v.getY() < -1 || v.getY() > 6.5 || age - bumped.getOrDefault(p.getUniqueId(), -99) < 20) continue;
                bumped.put(p.getUniqueId(), age);
                p.damage(3);
                p.setVelocity(new Vector(0, .5, v.getZ() > 1.6 ? .8 : -.9));
                p.playSound(o, Sound.BLOCK_BELL_USE, 1f, 1.4f);
            }
        }
    }
}
