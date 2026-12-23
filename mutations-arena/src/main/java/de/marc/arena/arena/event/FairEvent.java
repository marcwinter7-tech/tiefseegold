package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Albtraum-Jahrmarkt: das Glücksrad (ein Feld gilt für alle) und der entgleiste Zug. */
public final class FairEvent {
    private FairEvent() {}

    public static ArenaEvent of(SlotInstance a, String id) { return id.equals("glueckrad") ? new Wheel(a) : new Train(a); }

    /** Echte Blöcke für die Dauer des Films gegen das bewegte Modell tauschen. */
    abstract static class Swap extends FilmEvent {
        private final List<Block> gone = new ArrayList<>();

        Swap(SlotInstance a, String id, double warn, double seconds) { super(a, id, warn, seconds); }

        void swap(int x, int y, int z, Material m) {
            Block b = arena.relBlock(x, y, z);
            if (arena.isTemp(b)) return;
            arena.setTemp(b, m.createBlockData());
            gone.add(b);
        }

        /** Alles zurück; wer gerade darin steht, wird obenauf gesetzt. */
        void back() {
            for (Block b : gone) arena.restoreTemp(b);
            for (Player p : arena.fighters()) for (int i = 0; i < 3 && gone.stream().anyMatch(b -> b.getType().isSolid() && BoundingBox.of(b).overlaps(p.getBoundingBox())); i++) p.teleport(p.getLocation().add(0, 1.01, 0));
            gone.clear();
        }

        @Override
        public void restore() { back(); super.restore(); }
    }

    /** Felder in der Reihenfolge des Rads. */
    private enum Field {
        KOPF("<#c77dff><bold>Totenkopf!</bold> <gray>Doppelter Schaden für alle"), FEDER("<#8fe9ff><bold>Feder!</bold> <gray>In der Luft noch einmal springen"),
        GOLD("<#ffd15c><bold>Goldbarren!</bold> <gray>Gold für alle"), HERZ("<#ff7a9a><bold>Herz!</bold> <gray>Alle werden geheilt"),
        KUERBIS("<#ff9a3a><bold>Kürbis!</bold> <gray>Kürbisse auf die Köpfe"), SCHUH("<#ffe15a><bold>Schuh!</bold> <gray>Alle werden schnell");
        final String text;
        Field(String text) { this.text = text; }
    }

    private static final class Wheel extends Swap {
        private static final double STOP = 7.4;
        private final Field field;
        private final Set<UUID> held = new HashSet<>(), used = new HashSet<>(), pumpkins = new HashSet<>();

        Wheel(SlotInstance a) {
            super(a, "glueckrad", STOP, 12.4);
            field = Field.values()[a.random.nextInt(Field.values().length)];
        }

        @Override
        protected String part() { return field == Field.FEDER ? id : id + "_" + field.ordinal(); }

        @Override
        protected void effect(double k, int t) {
            // die Klappe ist im Film ein Modell, darunter bleibt der Boden fest
            if (t == 2) for (int x = -8; x <= 17; x++) for (int z = -16; z <= -13; z++) swap(x, -1, z, Material.BARRIER);
            if (k > .3 && k < 2.4) for (Player p : fighters()) {
                Vector v = rel(p);
                if (v.getX() < -9.4 || v.getX() > 18.4 || v.getZ() < -16.6 || v.getZ() > -12.2 || v.getY() > 3) continue;
                // das Rad hebt sich aus dem Boden: sanft zur Seite schieben
                p.setVelocity(new Vector(0, k > .9 ? .32 : .12, v.getZ() > -14.6 ? .34 : -.34));
                p.setFallDistance(0);
            }
            if (k > .9 && k < 2.4 && t % 2 == 0) arena.particle(Particle.BLOCK, arena.rel(4.5, .2, -14.5), 26, 6, .1, .8, .2, Material.SPRUCE_PLANKS.createBlockData());
            if (now(t, 2)) for (int y = 0; y <= 5; y++) for (int z = -16; z <= -15; z++) { solid(-9, y, z); solid(17, y, z); }
            if (now(t, 10.6)) clearSolid();
            if (now(t, STOP)) win();
            if (k > STOP) during(k, t);
            if (t == length - 2) back();
        }

        private void win() {
            for (Player p : arena.viewers()) p.sendActionBar(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(field.text));
            for (Player p : fighters()) {
                Location l = p.getLocation().add(0, 1, 0);
                switch (field) {
                    case KOPF -> arena.particle(Particle.WITCH, l, 24, .4, .7, .4, .1);
                    case FEDER -> { p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0, false, false, true)); arena.particle(Particle.CLOUD, l, 14, .4, .3, .4, .05); }
                    case GOLD -> { host.giveGold(p, 40, "Glücksrad"); sound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, .5f, 1.6f); }
                    case HERZ -> { double max = p.getAttribute(Attribute.MAX_HEALTH).getValue(); p.setHealth(Math.min(max, p.getHealth() + max * .35)); arena.particle(Particle.HEART, l, 10, .5, .6, .5, 0); }
                    case KUERBIS -> pumpkins.add(p.getUniqueId());
                    case SCHUH -> p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1, false, false, true));
                }
            }
            if (field == Field.KOPF) { arena.setFlag("totenkopf", true); sound(null, Sound.ENTITY_WITHER_AMBIENT, .4f, .7f); }
        }

        private void during(double k, int t) {
            switch (field) {
                case KOPF -> { if (t % 8 == 0) for (Player p : fighters()) arena.particle(Particle.WITCH, p.getLocation().add(0, 2.2, 0), 2, .2, .1, .2, 0); }
                case FEDER -> {
                    for (Player p : fighters()) {
                        UUID u = p.getUniqueId();
                        boolean j = p.getCurrentInput().isJump(), was = !held.add(u);
                        if (!j) held.remove(u);
                        if (grounded(p)) { used.remove(u); continue; }
                        if (!j || was || !used.add(u)) continue;
                        Vector d = p.getLocation().getDirection().setY(0);
                        p.setVelocity(p.getVelocity().add(d.lengthSquared() < .01 ? new Vector() : d.normalize().multiply(.25)).setY(.82));
                        p.setFallDistance(0);
                        arena.particle(Particle.CLOUD, p.getLocation(), 14, .4, .05, .4, .06);
                        sound(p.getLocation(), Sound.ENTITY_BREEZE_JUMP, .8f, 1.3f);
                    }
                }
                case KUERBIS -> {
                    // nur die Ansicht: die echte Rüstung bleibt, wo sie ist
                    if (t % 10 == 0) for (Player p : fighters()) if (pumpkins.contains(p.getUniqueId()))
                        for (Player v : arena.viewers()) v.sendEquipmentChange(p, EquipmentSlot.HEAD, new ItemStack(Material.CARVED_PUMPKIN));
                }
                default -> {}
            }
        }

        @Override
        public void restore() {
            arena.setFlag("totenkopf", false);
            for (UUID u : pumpkins) {
                Player p = org.bukkit.Bukkit.getPlayer(u);
                if (p != null) for (Player v : arena.world().getPlayers()) { ItemStack h = p.getInventory().getHelmet(); v.sendEquipmentChange(p, EquipmentSlot.HEAD, h == null ? new ItemStack(Material.AIR) : h); }
            }
            pumpkins.clear();
            super.restore();
        }
    }

    private static final class Train extends Swap {
        /** Kistenstapel auf der Bahn (wie im Bauplan): Mitte und Versatz der acht Kisten. */
        private static final int[][] STACK = {{-10, 14}, {-1, 17}, {16, -5}}, BOX = {{0, 0, 0}, {1, 0, 0}, {0, 0, 1}, {1, 0, 1}, {0, 1, 0}, {1, 1, 1}, {-1, 0, 1}, {0, 0, -1}};
        private static final int CARS = 5;
        private final Ride ride = new Ride(arena);
        private final java.util.Map<UUID, Integer> seat = new java.util.HashMap<>();
        private final String part;

        Train(SlotInstance a) {
            super(a, "geisterbahn", 2.55, 11.6);
            // der Film beginnt dort, wo der Zug gerade auf seiner Runde (29 s) ist
            int n = scene == null ? 0 : (int) Math.round(scene.calmTick() / 20.0) % 29;
            part = n == 0 ? id : id + "_" + n;
        }

        @Override
        protected String part() { return part; }

        @Override
        protected void effect(double k, int t) {
            if (t == 2) for (int[] s : STACK) for (int[] b : BOX) swap(s[0] + b[0], b[1], s[1] + b[2], Material.AIR);
            if (now(t, 1.9)) ramp();
            if (now(t, 8.4)) clearSolid();
            if (now(t, 10.6)) back();
            if (now(t, 3.2)) { arena.particle(Particle.BLOCK, arena.rel(-17, .4, 10.6), 60, 2, .3, 2, .3, Material.SPRUCE_PLANKS.createBlockData()); sound(arena.rel(-17, 1, 10.6), Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 1f, .6f); }
            if (scene == null || k < 2.6 || k > 6.6) return;
            for (int i = 0; i < CARS; i++) {
                Vector[] c = scene.spot("wagen" + i, part, k), ahead = scene.spot("wagen" + i, part, k + .1);
                if (c == null || ahead == null) continue;
                Vector dir = c[1].clone().setY(0);
                if (dir.lengthSquared() < .01) continue;
                dir.normalize();
                for (Player p : fighters()) {
                    if (ride.has(p)) { if (seat.getOrDefault(p.getUniqueId(), -1) == i) carry(p, ahead[0], dir, k); continue; }
                    Vector v = rel(p).subtract(c[0]);
                    double along = Math.abs(v.getX() * dir.getX() + v.getZ() * dir.getZ()), side = v.getX() * -dir.getZ() + v.getZ() * dir.getX();
                    if (along > 2.9 || Math.abs(side) > 2.1 || v.getY() > 3.4 || v.getY() < -1.9) continue;
                    if (v.getY() > .95 && k < 5.4 && ride.mount(p, arena.rel(0, 0, 0).add(ahead[0]).add(new Vector(0, 1.1, 0)))) {
                        seat.put(p.getUniqueId(), i);
                        sound(p.getLocation(), Sound.ENTITY_MINECART_RIDING, .6f, 1.4f);
                        continue;
                    }
                    if (!hit.add(p.getUniqueId())) continue;
                    // zur Seite aus der Bahn, ein klein wenig mitgerissen
                    double s = side >= 0 ? 1 : -1;
                    p.damage(6);
                    p.setVelocity(new Vector(-dir.getZ() * s * .95 + dir.getX() * .35, .72, dir.getX() * s * .95 + dir.getZ() * .35));
                    p.setFallDistance(0);
                    sound(p.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1f, .7f);
                    arena.particle(Particle.CRIT, p.getLocation().add(0, 1, 0), 24, .4, .6, .4, .4);
                }
            }
        }

        private void carry(Player p, Vector to, Vector dir, double k) {
            // vor der Rampe abspringen, zurück zum Platz
            if (k > 5.6) { Vector v = rel(p); p.setNoDamageTicks(10); ride.jump(p, new Vector(-v.getX(), 0, -v.getZ()).normalize().multiply(.45).add(dir.clone().multiply(.35)).setY(.75)); hit.add(p.getUniqueId()); return; }
            ride.move(p, arena.rel(0, 0, 0).add(to).add(new Vector(0, 1.1, 0)));
            // wer absteigt, soll nicht gleich vom nächsten Wagen erwischt werden
            if (!ride.has(p)) { hit.add(p.getUniqueId()); p.setVelocity(new Vector(-dir.getZ() * .6, .5, dir.getX() * .6)); }
        }

        /** Rampe (steht im Film schräg bei 6.6 / -21.3) als unsichtbare Stufen. */
        private void ramp() {
            double c = Math.cos(.5), s = Math.sin(.5);
            for (int x = -2; x <= 15; x++) for (int z = -31; z <= -12; z++) {
                double dx = x + .5 - 6.6, dz = z + .5 + 21.3, lx = dx * c - dz * s, lz = dx * s + dz * c;
                if (lx < -3 || lx > 4 || lz < -6 || lz > 6) continue;
                int h = (int) Math.floor((5.5 - lz) * .44);
                for (int y = Math.max(0, h - 1); y <= h; y++) solid(x, y, z);
            }
        }

        @Override
        public void restore() { ride.clear(); super.restore(); }
    }
}
