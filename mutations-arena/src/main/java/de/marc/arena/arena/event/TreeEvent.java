package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

/** Weltenbaum: Jahreszeitenwechsel und Wurzelgriff. */
public final class TreeEvent {
    private TreeEvent() {}

    public static ArenaEvent of(SlotInstance a, String id) { return id.equals("wurzeln") ? new Roots(a) : new Seasons(a); }

    /** Frühling heilt, Sommer macht schnell, Herbstwind schiebt, im Winter ist der Boden Eis. */
    private static final class Seasons extends FilmEvent {
        private static final double[] AT = {.95, 3.5, 6, 8.5, 10.9};
        private record Cell(Block floor, Block above, double r, int n, boolean green) {}
        private final List<Cell> cells = new ArrayList<>();
        private final int[] next = new int[5];

        Seasons(SlotInstance a) {
            super(a, "jahreszeiten", .95, 12);
            for (int x = -34; x <= 34; x++) for (int z = -30; z <= 34; z++) {
                double r = Math.hypot(x, z);
                if (r > 34) continue;
                Block b = a.relBlock(x, 0, z), up = a.relBlock(x, 1, z);
                if (up.getType().isOccluding()) { b = up; up = a.relBlock(x, 2, z); }
                if (!b.getType().isOccluding() && b.getType() != Material.WATER || a.isTemp(b) || a.isTemp(up) || !up.getType().isAir() && up.getType().isSolid()) continue;
                Material m = b.getType();
                cells.add(new Cell(b, up, r + a.random.nextDouble() * 4, a.random.nextInt(100), m == Material.GRASS_BLOCK || m == Material.MOSS_BLOCK));
            }
            cells.sort(java.util.Comparator.comparingDouble(Cell::r));
        }

        @Override
        protected void effect(double k, int t) {
            // jede neue Jahreszeit läuft als Welle von der Mitte nach außen
            for (int s = 0; s < 5; s++) for (; k >= AT[s] && next[s] < cells.size() && cells.get(next[s]).r <= (k - AT[s]) * 48; next[s]++) set(cells.get(next[s]), s);
            for (int s = 0; s < 4; s++) if (now(t, AT[s])) begin(s);
            if (k > .95 && k < 3.5) {
                if (t % 2 == 0) arena.particle(Particle.CHERRY_LEAVES, arena.rel(0, 7, 0), 9, 13, 3, 13, 0);
                if (t % 10 == 0) for (Player p : fighters()) arena.particle(Particle.HEART, p.getLocation().add(0, 2.2, 0), 1, .3, .2, .3, 0);
            } else if (k > 3.5 && k < 6) {
                if (t % 3 == 0) for (Player p : fighters()) if (p.isSprinting()) arena.particle(Particle.HAPPY_VILLAGER, p.getLocation().add(0, .3, 0), 2, .3, .2, .3, 0);
            } else if (k > 6.5 && k < 8.3) wind(k, t);
            else if (k > 8.5 && k < 10.9 && t % 2 == 0) arena.particle(Particle.SNOWFLAKE, arena.rel(0, 7, 0), 14, 14, 4, 14, .02);
        }

        private void begin(int s) {
            Location l = arena.rel(0, 1, 0);
            if (s == 0) { sound(l, Sound.BLOCK_CHERRY_LEAVES_PLACE, 1f, .8f); for (Player p : fighters()) p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 52, 2, false, false)); }
            if (s == 1) { sound(l, Sound.BLOCK_AZALEA_LEAVES_PLACE, 1f, .9f); for (Player p : fighters()) p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 52, 2, false, false)); }
            if (s == 2) sound(l, Sound.ENTITY_BREEZE_IDLE_AIR, 1f, .7f);
            if (s == 3) sound(l, Sound.BLOCK_GLASS_BREAK, .8f, .6f);
        }

        /** Böe von links nach rechts. Hinter Deckung oder geduckt steht man fester; über die Kante drückt sie niemanden. */
        private void wind(double k, int t) {
            double f = Math.min(1, Math.min((k - 6.5) * 2.5, (8.3 - k) * 2.5));
            if (t % 2 == 0) for (int i = 0; i < 3; i++) arena.particle(Particle.CLOUD, arena.rel(-26 + arena.random.nextDouble() * 40, 1.3 + arena.random.nextDouble() * 3, (arena.random.nextDouble() - .5) * 44), 0, 1, .02, 0, .7);
            for (Player p : fighters()) {
                Vector v = rel(p);
                if (v.getX() > 0 && Math.hypot(v.getX() + 3, v.getZ()) > 27) continue;
                boolean cover = false;
                for (int i = 1; i <= 3 && !cover; i++) cover = p.getEyeLocation().add(-i, -.4, 0).getBlock().getType().isOccluding();
                if (cover) continue;
                double w = .085 * f * (p.isSneaking() ? .4 : 1);
                Vector m = p.getVelocity();
                if (m.getX() < .62) p.setVelocity(m.setX(Math.min(.62, m.getX() + w * (grounded(p) ? 2.6 : 1))));
            }
        }

        private void set(Cell c, int s) {
            Material f = null, u = null;
            boolean water = c.floor.getType() == Material.WATER || c.floor.getType() == Material.ICE;
            switch (s) {
                case 0 -> { if (water) return; f = c.green || c.n < 26 ? Material.GRASS_BLOCK : null; u = c.n < 58 ? Material.PINK_PETALS : null; }
                case 1 -> { if (water) return; f = c.green || c.n < 38 ? Material.MOSS_BLOCK : null; u = c.green || c.n < 38 ? c.n % 3 == 0 ? Material.SHORT_GRASS : c.n % 11 == 0 ? Material.DANDELION : null : null; }
                case 2 -> { if (water) return; f = c.green ? Material.PODZOL : null; u = c.n < 60 ? Material.LEAF_LITTER : null; }
                case 3 -> { f = water ? Material.ICE : c.n < 60 ? Material.PACKED_ICE : c.n < 82 ? Material.BLUE_ICE : Material.SNOW_BLOCK; u = !water && c.n >= 82 ? Material.SNOW : null; }
                default -> { }
            }
            // was gerade abgebrochen ist oder als Wurzel dasteht, bleibt so
            if (arena.isTemp(c.floor) && (c.floor.getType().isAir() || TreeRule.DEAD.contains(c.floor.getType()))) return;
            if (f == null) arena.restoreTemp(c.floor); else arena.setTemp(c.floor, f.createBlockData());
            Material old = c.above.getType();
            if (s == 4 || u == null && s != 3) { arena.restoreTemp(c.above); return; }
            if (u == null) { if (!old.isAir()) arena.setTemp(c.above, Material.AIR.createBlockData()); return; }
            BlockData d = u.createBlockData();
            if (d instanceof org.bukkit.block.data.Segmentable g) { g.setSegmentAmount(1 + c.n % g.getMaximumSegmentAmount()); }
            if (d instanceof org.bukkit.block.data.Directional g) g.setFacing(List.of(org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.WEST).get(c.n % 4));
            arena.setTemp(c.above, d);
        }

        @Override
        public void restore() {
            for (Cell c : cells) set(c, 4);
            super.restore();
        }
    }

    /** Vier Wurzeln brechen aus dem Boden, werfen hoch, wer darüber steht, und bleiben als Bögen zum Klettern stehen. */
    private static final class Roots extends FilmEvent {
        /** Verlauf im Entwurf: Austritt, Scheitel, Wiedereintritt. */
        private static final double[][][] PATH = {
                {{-20, -2}, {-17, -1}, {-4, 1}, {10, 5}, {15, 8}}, {{17, -10}, {14, -10}, {3, -9}, {-8, -7}, {-12, -5}},
                {{-22, 10}, {-24, 9}, {-20, 5}, {-12, 1}, {-10, -2}}, {{21, 0}, {23, -1}, {18, -4}, {10, -8}, {9, -10}}};
        private record Bit(int x, int y, int z, BlockData d) {}
        private static List<Bit> all;
        private final List<Bit> wait = new ArrayList<>();
        private final List<Block> stand = new ArrayList<>();
        private final Set<UUID> rider = new HashSet<>();

        Roots(SlotInstance a) { super(a, "wurzeln", 2.0, 11); }

        @Override
        protected void effect(double k, int t) {
            if (k < 2 && k > .3 && t % 3 == 0) for (double[][] p : PATH) for (double[] q : new double[][]{p[0], p[4]}) {
                Location l = arena.rel(q[0] + .5, 1.1, q[1] + .5);
                arena.particle(Particle.BLOCK, l, 8, 1.6, .1, 1.6, 0, Material.DIRT.createBlockData());
                arena.particle(Particle.SMALL_FLAME, l, 3, 2, .1, 2, .01);
            }
            if (now(t, .3) || now(t, 1.1)) sound(arena.rel(0, 1, 0), Sound.BLOCK_ROOTED_DIRT_BREAK, 1.2f, .5f);
            // Durchbruch: erst an den Enden, dann läuft der Bogen zusammen
            for (int i = 0; i < 4; i++) for (int e = 0; e < 5; e++) if (now(t, 2 + i * .13 + e * .15)) burst(i, e);
            // steht der Bogen, wird er aus echten Blöcken gebaut (das Bild zeigt genau dieselben)
            if (now(t, 3.35)) { wait.addAll(load()); for (Player p : fighters()) lift(p); }
            if (k >= 3.35 && k < 8.6 && !wait.isEmpty() && t % 2 == 0) {
                List<org.bukkit.util.BoundingBox> who = new ArrayList<>();
                for (Player p : fighters()) who.add(p.getBoundingBox());
                wait.removeIf(b -> {
                    Block q = arena.relBlock(b.x, b.y, b.z);
                    if (!q.getType().isAir() && q.getType().isSolid() || arena.isTemp(q)) return true;
                    org.bukkit.util.BoundingBox box = org.bukkit.util.BoundingBox.of(q);
                    for (var w : who) if (w.overlaps(box)) return false;
                    arena.setTemp(q, b.d);
                    stand.add(q);
                    return true;
                });
            }
            if (now(t, 8.65)) { clear(); sound(arena.rel(0, 4, 0), Sound.BLOCK_ROOTED_DIRT_BREAK, 1.2f, .6f); for (Player p : fighters()) if (!grounded(p)) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false)); }
        }

        private void burst(int i, int e) {
            double[] q = PATH[i][e];
            Location l = arena.rel(q[0] + .5, 1, q[1] + .5);
            arena.particle(Particle.BLOCK, l, 60, 1.4, .8, 1.4, 0, Material.ACACIA_WOOD.createBlockData());
            arena.particle(Particle.EXPLOSION, l.clone().add(0, .6, 0), 2, .8, .3, .8, 0);
            if (e == 0) sound(l, Sound.ENTITY_GENERIC_EXPLODE, .9f, .7f);
            for (Player p : fighters()) {
                Vector v = rel(p);
                if (v.getY() > 5 || Math.hypot(v.getX() - q[0] - .5, v.getZ() - q[1] - .5) > 4.2 || !hit.add(p.getUniqueId())) continue;
                // hoch hinaus, dem Scheitel des Bogens entgegen – wer aufpasst, landet oben drauf
                double[] top = PATH[i][2];
                p.damage(e == 0 || e == 4 ? 5 : 3);
                p.setVelocity(new Vector((top[0] + .5 - v.getX()) * .045, 1.45, (top[1] + .5 - v.getZ()) * .045));
                p.setFallDistance(0);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 70, 0, false, false));
            }
        }

        /** Wer genau dort steht, wo die Wurzel wächst, wird von ihr hochgehoben, statt darin eingemauert zu werden. */
        private void lift(Player p) {
            org.bukkit.util.BoundingBox me = p.getBoundingBox().expand(.6, 0, .6);
            Vector v = rel(p);
            int px = (int) Math.floor(v.getX()), pz = (int) Math.floor(v.getZ()), top = -99;
            boolean in = false;
            for (Bit b : wait) {
                if (!b.d.getMaterial().isSolid()) continue;
                in |= me.overlaps(org.bukkit.util.BoundingBox.of(arena.relBlock(b.x, b.y, b.z)));
                if (Math.abs(b.x - px) <= 1 && Math.abs(b.z - pz) <= 1) top = Math.max(top, b.y);
            }
            if (!in || top < v.getY()) return;
            Location l = p.getLocation();
            l.setY(arena.rel(0, top + 1.1, 0).getY());
            p.teleport(l);
            p.setFallDistance(0);
        }

        private void clear() { for (Block b : stand) arena.restoreTemp(b); stand.clear(); wait.clear(); }

        @Override
        public void restore() { clear(); super.restore(); }

        private static synchronized List<Bit> load() {
            if (all != null) return all;
            List<Bit> l = new ArrayList<>();
            try (DataInputStream in = new DataInputStream(new GZIPInputStream(TreeEvent.class.getResourceAsStream("/spezial/weltenbaum_wurzeln.bin")))) {
                byte[] b = new byte[in.readInt()];
                in.readFully(b);
                List<BlockData> pal = new ArrayList<>();
                for (String s : new String(b, StandardCharsets.UTF_8).split("\n")) pal.add(Bukkit.createBlockData("minecraft:" + s));
                int n = in.readInt();
                for (int i = 0; i < n; i++) l.add(new Bit(in.readShort(), in.readShort(), in.readShort(), pal.get(in.readShort())));
            } catch (IOException e) { throw new IllegalStateException(e); }
            l.sort(java.util.Comparator.comparingInt(Bit::y));
            return all = l;
        }
    }
}
