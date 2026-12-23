package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Lichtstege links und rechts der Plattform: jedes Feld wird rot, schaltet sich kurz ab und kommt wieder (Takt 13,3 s, wie im Film). */
final class NeonRule implements MapRule {
    private final SlotInstance arena;
    private final int[] state = new int[12];

    NeonRule(SlotInstance arena) { this.arena = arena; }

    @Override
    public void tick(int age) {
        if (arena.scene() == null) return;
        double t = 20 + arena.scene().calmTick() / 20.0;
        for (int i = 0; i < 12; i++) {
            double c = (t + i % 6 * 2.3 + (i > 5 ? 4 : 0)) % (40 / 3.0);
            int s = c < 8.6 || c > 13 ? 1 : c < 10.6 ? 2 : 3;
            if (s == state[i]) continue;
            int was = state[i];
            state[i] = s;
            boolean right = i > 5;
            int x0 = right ? 31 + i % 6 / 3 * 4 : -34 - i % 6 / 3 * 4, z0 = -10 + i % 3 * 4 + (right ? 0 : 4);
            for (int x = x0; x < x0 + 4; x++) for (int z = z0; z < z0 + 4; z++) {
                Block b = arena.relBlock(x, -1, z);
                if (s < 3) { if (b.getType().isAir()) arena.setTemp(b, Material.BARRIER.createBlockData()); }
                else if (b.getType() == Material.BARRIER) arena.restoreTemp(b);
            }
            if (was != 0) for (Player p : arena.fighters()) if (p.getLocation().distanceSquared(arena.rel(x0 + 2, 0, z0 + 2)) < 60)
                p.playSound(p.getLocation(), s == 2 ? Sound.BLOCK_NOTE_BLOCK_BIT : s == 3 ? Sound.BLOCK_BEACON_DEACTIVATE : Sound.BLOCK_BEACON_ACTIVATE, .6f, s == 2 ? .6f : 1.6f);
        }
    }
}
