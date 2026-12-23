package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Neonfall: ONI-9 zerteilt die Plattform (klinge), die Stadt wird gehackt (hack), Geldtransporter mit Hubschrauber (jagd). */
public final class NeonEvent {
    private NeonEvent() {}

    public static ArenaEvent of(SlotInstance a, String id) {
        return switch (id) { case "klinge" -> new Blade(a); case "hack" -> new Hack(a); default -> new Chase(a); };
    }

    /** Abstand zur Schnittlinie durch die Mitte (mit Vorzeichen). */
    static double cut(double x, double z) { return x * .872 - z * .489; }

    private static final class Blade extends FilmEvent {
        /** Spalt, sortiert von der Mitte nach außen */
        private final List<int[]> gap = new ArrayList<>();
        private final List<Block> gone = new ArrayList<>();
        private int next;

        Blade(SlotInstance a) {
            super(a, "klinge", 2.45, 12.5);
            for (int x = -32; x <= 32; x++) for (int z = -26; z <= 26; z++) if (Math.abs(cut(x + .5, z + .5)) < 2.9) gap.add(new int[]{x, z});
            gap.sort(Comparator.comparingDouble(q -> Math.hypot(q[0], q[1])));
        }

        @Override
        protected void effect(double k, int t) {
            if (now(t, 2.45)) {
                for (Player p : fighters()) {
                    Vector v = rel(p);
                    double d = cut(v.getX(), v.getZ());
                    if (Math.abs(d) > 1.5 || v.getY() > 12 || v.getY() < -2) continue;
                    p.damage(8);
                    p.setVelocity(new Vector(d >= 0 ? .95 : -.95, .55, d >= 0 ? -.5 : .5));
                    p.setFallDistance(0);
                }
                for (int i = -5; i <= 5; i++) {
                    Location l = arena.rel(i * 5 * .489, .4, i * 5 * .872);
                    arena.particle(Particle.SWEEP_ATTACK, l, 3, .8, .4, .8, 0);
                    arena.particle(Particle.LAVA, l, 8, .7, .2, 1.5, 0);
                    arena.particle(Particle.ELECTRIC_SPARK, l, 24, .5, .6, 1.8, .5);
                }
            }
            // die Hälften reißen von der Mitte nach außen auf
            if (k >= 2.45 && next < gap.size()) for (int n = 0; n < 45 && next < gap.size(); n++) open(gap.get(next++));
            if (k > 3 && k < 10 && t % 8 == 0) for (int i = -4; i <= 4; i++) arena.particle(Particle.FLAME, arena.rel(i * 5.5 * .489, -1.5, i * 5.5 * .872), 4, 1.4, .5, 1.4, .02);
            if (now(t, 10.1)) sound(arena.rel(0, 0, 0), Sound.BLOCK_PISTON_CONTRACT, 1.4f, .5f);
            if (now(t, 10.4)) close();
        }

        private void open(int[] q) {
            boolean edge = Math.abs(cut(q[0] + .5, q[1] + .5)) >= 2;
            for (int y = edge ? -7 : 16; edge ? y <= -1 : y >= -9; y += edge ? 1 : -1) {
                Block b = arena.relBlock(q[0], y, q[1]);
                if (b.getType().isAir() || arena.isTemp(b)) continue;
                if (edge && !b.getType().isOccluding()) continue;
                if (!edge && y >= -1 && y < 1 && (q[0] + q[1] & 3) == 0) arena.particle(Particle.BLOCK, b.getLocation().add(.5, .5, .5), 10, .3, .3, .3, .1, b.getBlockData());
                arena.setTemp(b, edge ? (y > -4 ? Material.SHROOMLIGHT : Material.MAGMA_BLOCK).createBlockData() : Material.AIR.createBlockData());
                gone.add(b);
            }
        }

        private void close() {
            for (Player p : fighters()) {
                // wer gerade im Spalt hängt, wird mit angehoben statt eingeklemmt
                Vector v = rel(p);
                if (Math.abs(cut(v.getX(), v.getZ())) < 2.6 && v.getY() < 0 && v.getY() > -4) { Location l = p.getLocation(); l.setY(arena.rel(0, .05, 0).getY()); p.teleport(l); p.setFallDistance(0); }
            }
            for (Block b : gone) if (arena.isTemp(b)) arena.restoreTemp(b);
            gone.clear();
        }

        @Override
        public void restore() { close(); super.restore(); }
    }

    private static final class Hack extends FilmEvent {
        /** Bodenfelder (4 × 4) in drei Wellen zu je neun, Mitte x/z – gleiche Reihenfolge wie im Film */
        private static final int[][] FIELD = {{-16, -12}, {-4, 8}, {-8, 0}, {20, -16}, {-4, -8}, {12, 4}, {4, 8}, {4, 4}, {4, 16}, {-12, 8}, {-8, -4}, {0, 4}, {8, -4}, {-12, -8}, {16, 8}, {-16, 0}, {20, -4}, {20, -16}, {8, -8}, {20, -4}, {-16, 12}, {-8, -12}, {-12, 8}, {12, -8}, {4, 12}, {-12, -16}, {-20, 16}};
        private static final double[] WAVE = {3.6, 5.2, 6.8};
        private static final NamespacedKey KEY = new NamespacedKey("mutationsarena", "systemabsturz");
        private final List<Player> light = new ArrayList<>();

        Hack(SlotInstance a) { super(a, "hack", 1.2, 12.5); }

        @Override
        protected void effect(double k, int t) {
            if (now(t, 1.4)) for (Player p : fighters()) {
                mod(p, Attribute.GRAVITY, -.68);
                mod(p, Attribute.JUMP_STRENGTH, .45);
                p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 168, 0, false, false, false));
                light.add(p);
            }
            if (k > 1.4) for (Player p : light) p.setFallDistance(0);
            if (now(t, 9.4)) end();
            for (int w = 0; w < 3; w++) {
                if (now(t, WAVE[w] - .95)) sound(null, Sound.BLOCK_NOTE_BLOCK_BIT, .7f, .7f + w * .2f);
                if (k < WAVE[w] || k > WAVE[w] + .3) continue;
                for (Player p : fighters()) {
                    Vector v = rel(p);
                    if (v.getY() > 12) continue;
                    for (int i = w * 9; i < w * 9 + 9; i++) {
                        if (Math.abs(v.getX() - FIELD[i][0]) > 2.1 || Math.abs(v.getZ() - FIELD[i][1]) > 2.1 || !hit.add(new java.util.UUID(p.getUniqueId().getMostSignificantBits(), p.getUniqueId().getLeastSignificantBits() + w))) continue;
                        p.damage(5);
                        p.setVelocity(new Vector(p.getVelocity().getX(), .95, p.getVelocity().getZ()));
                        arena.particle(Particle.ELECTRIC_SPARK, p.getLocation().add(0, 1, 0), 30, .4, .8, .4, .4);
                    }
                }
            }
        }

        private static void mod(Player p, Attribute a, double v) {
            AttributeInstance i = p.getAttribute(a);
            if (i == null) return;
            i.removeModifier(KEY);
            if (v != 0) i.addTransientModifier(new AttributeModifier(KEY, v, AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.ANY));
        }

        private void end() {
            for (Player p : light) { mod(p, Attribute.GRAVITY, 0); mod(p, Attribute.JUMP_STRENGTH, 0); p.removePotionEffect(PotionEffectType.GLOWING); p.setFallDistance(0); }
            // beim Neustart fällt niemand mehr mit Schaden
            for (Player p : light) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
            light.clear();
        }

        @Override
        public void restore() { end(); super.restore(); }
    }

    private static final class Chase extends FilmEvent {
        private static final double[][] GOLD = {{-8, 3}, {6, 7}, {-3, -8}, {9, -4}, {2, 13}, {-16, 1}}, SHOT = {{4.7, 9, 5}, {6.1, -8, 2}, {7.5, 3, -8}};
        private int taken;

        Chase(SlotInstance a) { super(a, "jagd", 3.6, 12.5); }

        @Override
        protected void effect(double k, int t) {
            if (now(t, 3.6)) {
                arena.particle(Particle.LAVA, arena.rel(3, 3, 4), 40, 2, 1, 2, 0);
                for (Player p : fighters()) { Vector v = rel(p); double d = Math.hypot(v.getX() - 3, v.getZ() - 4); if (d < 7 && v.getY() < 8) p.setVelocity(new Vector((v.getX() - 3) / Math.max(1, d) * .6, .35, (v.getZ() - 4) / Math.max(1, d) * .6)); }
            }
            if (k > 4.6 && k < 11.4) for (int i = 0; i < GOLD.length; i++) {
                if ((taken & 1 << i) != 0) continue;
                Location l = arena.rel(GOLD[i][0], .8, GOLD[i][1]);
                if (t % 12 == 0) arena.particle(Particle.WAX_ON, l, 4, .7, .6, .7, .1);
                for (Player p : fighters()) {
                    Vector v = rel(p);
                    if (Math.hypot(v.getX() - GOLD[i][0], v.getZ() - GOLD[i][1]) > 1.9 || Math.abs(v.getY()) > 2) continue;
                    taken |= 1 << i;
                    host.giveGold(p, 40, "Goldkiste");
                    if (scene != null) scene.hide("kiste", i, (int) (240 - t));
                    arena.particle(Particle.BLOCK, l, 40, .5, .5, .5, .1, Material.GOLD_BLOCK.createBlockData());
                    sound(l, Sound.ENTITY_PLAYER_LEVELUP, .8f, 1.5f);
                    break;
                }
            }
            for (double[] s : SHOT) {
                if (k < s[0] + .52 || k > s[0] + 1.2) continue;
                if (t % 2 == 0) arena.particle(Particle.CRIT, arena.rel(s[1], .3, s[2]), 24, 1.8, .2, 1.8, .3);
                if (!now(t, s[0] + .62) && !now(t, s[0] + .9)) continue;
                arena.particle(Particle.EXPLOSION, arena.rel(s[1], .5, s[2]), 5, 1.6, .2, 1.6, 0);
                for (Player p : fighters()) {
                    Vector v = rel(p);
                    if (Math.hypot(v.getX() - s[1], v.getZ() - s[2]) > 3.6 || v.getY() > 6 || roof(p, 8)) continue;
                    p.setNoDamageTicks(0);
                    p.damage(3.5);
                }
            }
        }
    }
}
