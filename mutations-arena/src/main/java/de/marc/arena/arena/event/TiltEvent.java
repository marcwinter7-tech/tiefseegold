package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Bukkit;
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
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Kippstadt: Die Schwerkraft kippt (alle fallen auf den Platz der oberen Stadt und wieder zurück) und die letzte Straßenbahn. */
public final class TiltEvent {
    private TiltEvent() {}

    /** Gleis, auf dem die letzte Bahn fährt (Mitte, z im Entwurf). */
    private static final double TRACK = 13;

    public static ArenaEvent of(SlotInstance a, String id) { return id.equals("kippen") ? new Flip(a) : new Tram(a); }

    /** Lose Dinge aus dem Bauplan: Markstände (Mitte wie im Entwurf) und alles, was als Kiste auf dem Boden steht. */
    private static final int[][] STANDS = {{-14, 3}, {14, 4}, {-5, -17}, {6, -18}, {16, -7}};
    private static final Set<Material> CRATES = Set.of(Material.BARREL, Material.SPRUCE_PLANKS, Material.HAY_BLOCK, Material.OAK_PLANKS, Material.BOOKSHELF, Material.NOTE_BLOCK, Material.RED_WOOL, Material.WHITE_WOOL);

    private static boolean stand(int x, int z) {
        for (int[] s : STANDS) if (x >= s[0] - 3 && x <= s[0] + 2 && z >= s[1] - 2 && z <= s[1] + 2) return true;
        return false;
    }

    /** Freistehende Kisten auf dem Pflaster (nichts, was zu Haus, Terrasse oder Beet gehört). */
    private static List<int[]> crates(SlotInstance a, boolean rail) {
        List<int[]> out = new ArrayList<>();
        for (int x = -22; x <= 22; x++) for (int z = -20; z <= 15; z++) {
            if (stand(x, z) || rail != (z >= 12 && z <= 14)) continue;
            for (int y = 0; y <= 1; y++) if (CRATES.contains(a.relBlock(x, y, z).getType())) out.add(new int[]{x, y, z});
        }
        return out;
    }

    // ------------------------------------------------------------------ Kippen

    private static final class Flip extends FairEvent.Swap {
        private static final NamespacedKey PULL = new NamespacedKey("mutationsarena", "kippen"), SAFE = new NamespacedKey("mutationsarena", "kippen_fall");
        /** Sekunden: Abheben, Bühnenwechsel (Hälfte des Wegs), Rückweg und wieder Wechsel. */
        private static final double UP = 1.7, OVER = 3.75, BACK = 8.9, HOME = 10.95;
        private final Set<UUID> touched = new HashSet<>(), air = new HashSet<>();
        private final Map<UUID, Vector> last = new HashMap<>();
        private final List<int[]> loose = new ArrayList<>();

        Flip(SlotInstance a) { super(a, "kippen", UP, 12.5); }

        @Override
        protected void effect(double k, int t) {
            if (scene == null) return;
            if (t == 2) {
                for (int[] s : STANDS) for (int x = -3; x <= 2; x++) for (int y = 0; y <= 5; y++) for (int z = -2; z <= 2; z++) take(s[0] + x, y, s[1] + z);
                for (int[] c : crates(arena, false)) take(c[0], c[1], c[2]);
            }
            for (Player p : fighters()) { modifier(p, Attribute.SAFE_FALL_DISTANCE, SAFE, 200); p.setFallDistance(0); }
            if (k > .5 && k < UP && t % 6 == 0) arena.particle(Particle.REVERSE_PORTAL, arena.rel(0, .3, -3), 30, 12, .1, 12, .05);
            boolean lift = k >= UP && k < OVER || k >= BACK && k < HOME;
            if (now(t, UP) || now(t, BACK)) { clearSolid(); sound(null, Sound.ENTITY_BREEZE_WIND_BURST, .6f, .6f); for (Player p : fighters()) p.setVelocity(new Vector(0, .3, 0)); }
            for (Player p : fighters()) {
                if (lift) { pull(p, -.045); if (grounded(p) && t % 5 == 0) p.setVelocity(new Vector(0, .3, 0)); }
                else modifier(p, Attribute.GRAVITY, PULL, 0);
            }
            if (now(t, OVER)) change(true);
            if (now(t, HOME)) change(false);
            if (t > OVER * 20 && t < HOME * 20) late(true); else if (t > HOME * 20) late(false);
            // Stände und Kisten liegen jetzt auf dem oberen Platz
            if (now(t, 5.2)) for (int[] b : loose) solid(-1 - b[0], (int) scene.stageUp() + b[1], b[2]);
            if (t == length - 8) back();
            land(k);
            last.clear();
            for (Player p : arena.viewers()) last.put(p.getUniqueId(), p.getLocation().toVector());
        }

        private void take(int x, int y, int z) {
            Block b = arena.relBlock(x, y, z);
            if (b.getType().isAir() || b.getType() == Material.LIGHT) return;
            loose.add(new int[]{x, y, z});
            swap(x, y, z, Material.AIR);
        }

        private void modifier(Player p, Attribute a, NamespacedKey key, double v) {
            AttributeInstance i = p.getAttribute(a);
            if (i == null) return;
            AttributeModifier m = i.getModifier(key);
            if (m != null && m.getAmount() == v || m == null && v == 0) return;
            if (m != null) i.removeModifier(key);
            if (v != 0) i.addTransientModifier(new AttributeModifier(key, v, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
            touched.add(p.getUniqueId());
        }

        /** Schwerkraft auf den Wert g bringen, auch wenn eine Mutation sie schon verändert hat. */
        private void pull(Player p, double g) {
            AttributeInstance i = p.getAttribute(Attribute.GRAVITY);
            if (i == null || i.getModifier(PULL) != null) return;
            double base = i.getBaseValue(), f = base == 0 ? 1 : Math.max(.2, i.getValue() / base);
            modifier(p, Attribute.GRAVITY, PULL, g / f - base);
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
        }

        /** Alle an dieselbe Stelle der Welt auf der anderen Bühne; Blick und Tempo drehen sich mit, im Blitz sieht man den Wechsel nicht. */
        private void change(boolean on) {
            scene.flip(on);
            for (Player p : arena.viewers()) { turn(p, true); host.flash(p, on ? 0xA9C4FF : 0xFFDDA0, .95); }
            for (Player p : fighters()) { modifier(p, Attribute.GRAVITY, PULL, 0); air.add(p.getUniqueId()); }
            hitGround = false;
        }

        private void turn(Player p, boolean keep) {
            Location l = p.getLocation();
            Vector to = scene.over(rel(p)), before = last.get(p.getUniqueId()), v = before == null ? new Vector() : l.toVector().subtract(before), d = l.getDirection();
            // nicht im Dach des Turms oder hinter der Wand landen
            double r = Math.hypot(to.getX(), to.getZ());
            if (r > 24) { to.setX(to.getX() * 24 / r); to.setZ(to.getZ() * 24 / r); }
            Location n = arena.rel(to.getX(), to.getY(), to.getZ());
            n.setDirection(new Vector(-d.getX(), -d.getY(), d.getZ()));
            if (p.isInsideVehicle()) p.leaveVehicle();
            p.teleport(n);
            if (keep && v.lengthSquared() < 16) p.setVelocity(new Vector(-v.getX(), Math.min(-.2, -Math.abs(v.getY())), v.getZ()));
            p.setFallDistance(0);
        }

        /** Wer auf der falschen Bühne auftaucht (Wiedereinstieg, Zuschauer), kommt nach. */
        private void late(boolean up) {
            for (Player p : arena.viewers()) if (rel(p).getY() > scene.stageUp() - 15 != up) { turn(p, false); air.add(p.getUniqueId()); }
        }

        private boolean hitGround;

        private void land(double k) {
            for (Player p : fighters()) {
                if (!air.contains(p.getUniqueId()) || !grounded(p) && !p.isInWater()) continue;
                air.remove(p.getUniqueId());
                arena.particle(Particle.CLOUD, p.getLocation(), 26, .8, .1, .8, .08);
                sound(p.getLocation(), Sound.ENTITY_GENERIC_BIG_FALL, .8f, .8f);
                if (!hitGround) { hitGround = true; arena.particle(Particle.CAMPFIRE_COSY_SMOKE, p.getLocation(), 12, 3, .2, 3, .02); }
            }
        }

        @Override
        public void restore() {
            if (scene != null) {
                scene.flip(false);
                // abgebrochen, während alle oben sind: sicher auf den unteren Platz stellen
                for (Player p : arena.viewers()) if (rel(p).getY() > scene.stageUp() - 15) {
                    Vector v = scene.over(rel(p));
                    Location l = arena.rel(Math.max(-20, Math.min(20, v.getX())), 14, Math.max(-20, Math.min(20, v.getZ())));
                    while (l.getY() > arena.rel(0, 0, 0).getY() && l.clone().subtract(0, 1, 0).getBlock().isPassable()) l.subtract(0, 1, 0);
                    l.setDirection(p.getLocation().getDirection());
                    p.teleport(l);
                    p.setFallDistance(0);
                }
            }
            for (UUID u : touched) {
                Player p = Bukkit.getPlayer(u);
                if (p == null) continue;
                AttributeInstance g = p.getAttribute(Attribute.GRAVITY), f = p.getAttribute(Attribute.SAFE_FALL_DISTANCE);
                if (g != null) g.removeModifier(PULL);
                if (f != null) f.removeModifier(SAFE);
                p.setFallDistance(0);
            }
            touched.clear();
            super.restore();
        }
    }

    // ------------------------------------------------------------------ Letzte Bahn

    private static final class Tram extends FairEvent.Swap {
        private final Ride ride = new Ride(arena);
        private final Map<UUID, Integer> seat = new HashMap<>();
        private final Set<UUID> safe = new HashSet<>();

        Tram(SlotInstance a) { super(a, "strassenbahn", 3, 11.5); }

        @Override
        protected void effect(double k, int t) {
            if (scene == null) return;
            if (t == 2) for (int[] c : crates(arena, true)) swap(c[0], c[1], c[2], Material.AIR);
            // die Schienen zittern, bevor sie kommt
            if (k > .6 && k < 3 && t % 3 == 0) arena.particle(Particle.ELECTRIC_SPARK, arena.rel(arena.random.nextDouble() * 44 - 22, .3, TRACK + (arena.random.nextBoolean() ? 2 : -2)), 4, .6, .05, .1, .05);
            if (now(t, 10.4)) back();
            for (UUID u : safe) { Player p = Bukkit.getPlayer(u); if (p != null) p.setFallDistance(0); }
            for (int i = 0; i < 2; i++) {
                Vector[] now = scene.spot("redbahn", id, k, i), next = scene.spot("redbahn", id, k + .1, i);
                if (now == null || next == null) continue;
                for (Player p : fighters()) {
                    if (ride.has(p)) { if (seat.getOrDefault(p.getUniqueId(), -1) == i) carry(p, next, k); continue; }
                    if (k < 2.6 || k > 4.6 || now[0].getY() > 6) continue;
                    Vector v = rel(p).subtract(now[0]);
                    if (Math.abs(v.getX()) > 6.6 || Math.abs(v.getZ()) > 2.5 || v.getY() > 9 || v.getY() < -1) continue;
                    // wer im richtigen Moment springt (oder auf einer Kiste steht), sitzt auf dem Dach
                    if (v.getY() > .6 && ride.mount(p, seatAt(next))) {
                        seat.put(p.getUniqueId(), i);
                        safe.add(p.getUniqueId());
                        fall(p, true);
                        sound(p.getLocation(), Sound.BLOCK_BELL_USE, .8f, 1.5f);
                        continue;
                    }
                    if (!hit.add(p.getUniqueId())) continue;
                    p.damage(7);
                    p.setVelocity(new Vector(-.5, .75, v.getZ() >= 0 ? 1.05 : -1.05));
                    p.setFallDistance(0);
                    sound(p.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1f, .6f);
                    arena.particle(Particle.CRIT, p.getLocation().add(0, 1, 0), 26, .4, .6, .4, .4);
                }
            }
        }

        private Location seatAt(Vector[] s) { Vector v = s[0].clone().add(s[2].clone().multiply(7.4)); return arena.rel(v.getX(), v.getY() - (s[2].getY() < 0 ? 1.8 : 0), v.getZ()); }

        private void carry(Player p, Vector[] s, double k) {
            if (k < 8.6) { if (!ride.move(p, seatAt(s))) hit.add(p.getUniqueId()); return; }
            // über dem Platz loslassen und zurückfallen
            Vector v = rel(p);
            ride.jump(p, new Vector(-Math.signum(v.getX()) * Math.min(.4, Math.abs(v.getX()) / 30), -.2, -.25));
            sound(p.getLocation(), Sound.ENTITY_BREEZE_JUMP, .8f, .8f);
        }

        private void fall(Player p, boolean on) {
            AttributeInstance f = p.getAttribute(Attribute.SAFE_FALL_DISTANCE);
            if (f == null) return;
            f.removeModifier(Flip.SAFE);
            if (on) f.addTransientModifier(new AttributeModifier(Flip.SAFE, 200, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        }

        @Override
        public void restore() {
            ride.clear();
            // wer noch fällt, soll sich dabei nichts tun
            Set<UUID> s = new HashSet<>(safe);
            if (!s.isEmpty() && arena.plugin().isEnabled()) Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> { for (UUID u : s) { Player p = Bukkit.getPlayer(u); if (p != null) { p.setFallDistance(0); fall(p, false); } } }, 60L);
            safe.clear();
            super.restore();
        }
    }
}
