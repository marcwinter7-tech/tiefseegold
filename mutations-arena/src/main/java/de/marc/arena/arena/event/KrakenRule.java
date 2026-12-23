package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Vier Wrackteile neben dem Schiff: 13,5 s angelegt, dann reißt der Strudel sie weg, nach 22 s treibt Ersatz heran. */
final class KrakenRule implements MapRule {
    private static final double[][] CHIP = {{6, 24, 0}, {-20, 25, .25}, {10, -25, .5}, {-16, -26, .75}};
    private final SlotInstance arena;
    private final boolean[] there = new boolean[4];

    KrakenRule(SlotInstance arena) { this.arena = arena; }

    @Override
    public void tick(int age) {
        if (arena.scene() == null) return;
        double t = 20 + arena.scene().calmTick() / 20.0;
        for (int i = 0; i < 4; i++) {
            double c = (t / 22 + CHIP[i][2]) % 1 * 22;
            boolean on = c < 13.5 || c > 21.6;
            if (c > 12 && c < 13.5 && age % 10 == 0) {
                arena.particle(Particle.SPLASH, arena.rel(CHIP[i][0], .2, CHIP[i][1]), 16, 2, .2, 2, .1);
                for (Player p : arena.fighters()) if (p.getLocation().distanceSquared(arena.rel(CHIP[i][0], 0, CHIP[i][1])) < 30) p.playSound(p.getLocation(), Sound.BLOCK_WOOD_BREAK, .8f, .6f);
            }
            if (on == there[i]) continue;
            there[i] = on;
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                if (x * x + z * z > 9) continue;
                Block b = arena.relBlock((int) CHIP[i][0] + x, -1, (int) CHIP[i][1] + z);
                if (on) { if (b.getType().isAir()) arena.setTemp(b, Material.BARRIER.createBlockData()); }
                else if (b.getType() == Material.BARRIER) arena.restoreTemp(b);
            }
        }
    }
}
