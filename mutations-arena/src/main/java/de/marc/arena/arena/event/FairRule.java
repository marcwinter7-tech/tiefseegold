package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Lightable;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Albtraum-Jahrmarkt: Die Buden gehen reihum aus (wer im Dunkeln steht, nimmt Schaden), das Pferdekarussell nimmt Leute mit. */
final class FairRule implements MapRule {
    /** Mitte der Buden (wie im Bauplan) und Blickrichtung der Theke. */
    static final int[][] BOOTH = {{2, 0, 25, 0, -1}, {-9, -2, 35, 0, -1}, {25, 0, 5, -1, 0}, {25, 0, -7, -1, 0}, {22, 0, -19, -1, 0}, {-26, 0, -3, 1, 0}, {-23, 0, -16, 1, 0}, {-11, 0, 24, 0, -1}};
    /** So lange ist jede Bude dunkel (Sekunden); die ersten Augenblicke tun noch nicht weh. */
    private static final double EACH = 7.25, GRACE = 1.6;
    /** Karussell: Halbmesser und Drehtempo wie in der Kulisse (vier Runden in 58 s). */
    private static final double DISC = 9.4, SPIN = 4 * 2 * Math.PI / 58;

    private final SlotInstance arena;
    private final List<Block> off = new ArrayList<>();
    private final Map<UUID, Integer> inside = new HashMap<>();
    private int dark = -1;

    FairRule(SlotInstance arena) { this.arena = arena; }

    @Override
    public void tick(int age) {
        if (arena.scene() == null) return;
        carousel();
        double t = (20 + arena.scene().calmTick() / 20.0) / EACH;
        int now = (int) Math.floor(t) % 8;
        if (now != dark) {
            for (Block b : off) arena.restoreTemp(b);
            off.clear();
            inside.clear();
            dark = now;
            turnOff(BOOTH[now]);
        }
        double since = (t - Math.floor(t)) * EACH;
        int[] b = BOOTH[dark];
        Location mid = arena.rel(b[0] + .5, b[1] + 2, b[2] + .5);
        if (age % 6 == 0) arena.particle(Particle.LARGE_SMOKE, mid, 5, 2.4, 1.2, 2.4, .01);
        if (age % 9 == 0) arena.particle(Particle.SOUL, mid, 2, 2.4, 1, 2.4, .02);
        if (age % 20 != 0 || since < GRACE) return;
        for (Player p : arena.fighters()) {
            if (!in(p, b)) { inside.remove(p.getUniqueId()); continue; }
            int n = inside.merge(p.getUniqueId(), 1, Integer::sum);
            p.damage(n > 3 ? 2 : 1);
            p.playSound(p.getLocation(), Sound.ENTITY_VEX_CHARGE, .6f, .7f);
            p.sendActionBar(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<#ff4f9a>Hier ist es dunkel! <gray>Raus aus der Bude!"));
        }
    }

    private boolean in(Player p, int[] b) {
        Location l = p.getLocation(), o = arena.rel(b[0] + .5, b[1], b[2] + .5);
        double x = l.getX() - o.getX(), z = l.getZ() - o.getZ(), front = x * b[3] + z * b[4], side = Math.abs(x * b[4] + z * b[3]);
        return side < 5.3 && front > -3.6 && front < 5.2 && l.getY() > o.getY() - 1 && l.getY() < o.getY() + 6;
    }

    /** Alles, was in und an der Bude leuchtet, geht aus. */
    private void turnOff(int[] b) {
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) for (int y = 0; y <= 11; y++) {
            Block k = arena.relBlock(b[0] + x, b[1] + y, b[2] + z);
            if (arena.isTemp(k)) continue;
            BlockData d = k.getBlockData(), n = null;
            boolean own = Math.abs(x) <= 6 && Math.abs(z) <= 6;
            switch (k.getType()) {
                case LIGHT -> { if (((Light) d).getLevel() > 0) n = Material.AIR.createBlockData(); }
                case SHROOMLIGHT -> n = own ? Material.STRIPPED_DARK_OAK_LOG.createBlockData() : null;
                case LANTERN -> n = own ? Material.AIR.createBlockData() : null;
                case JACK_O_LANTERN -> { if (own) { Directional c = (Directional) Material.CARVED_PUMPKIN.createBlockData(); c.setFacing(((Directional) d).getFacing()); n = c; } }
                default -> { if (own && d instanceof Lightable l && l.isLit()) { l.setLit(false); n = l; } }
            }
            if (n == null) continue;
            arena.setTemp(k, n);
            off.add(k);
        }
        Location l = arena.rel(b[0] + .5, b[1] + 3, b[2] + .5);
        for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_REDSTONE_TORCH_BURNOUT, 1.2f, .6f);
    }

    /** Wer still auf der Scheibe steht, fährt mit; wer läuft oder gerade getroffen wurde, bewegt sich frei. */
    private void carousel() {
        for (Player p : arena.fighters()) {
            Location l = p.getLocation(), o = arena.rel(.5, 0, .5);
            double x = l.getX() - o.getX(), z = l.getZ() - o.getZ(), r = Math.hypot(x, z), y = l.getY() - o.getY();
            if (r > DISC || r < 1 || y < .9 || y > 1.3 || !((Entity) p).isOnGround() || p.isInsideVehicle() || p.getNoDamageTicks() > p.getMaximumNoDamageTicks() / 2) continue;
            Input i = p.getCurrentInput();
            if (i.isForward() || i.isBackward() || i.isLeft() || i.isRight() || i.isJump() || i.isSneak()) continue;
            // gleiche Drehrichtung wie die Kulisse, ein wenig nach innen, damit man nicht hinausgetragen wird
            // 1,83: Bodenreibung, die der Server vor dem Senden abzieht (gemessen)
            double v = SPIN * r / 20 * 1.83;
            p.setVelocity(new Vector(-z / r * v - x / r * v * .04, p.getVelocity().getY(), x / r * v - z / r * v * .04));
        }
    }
}
