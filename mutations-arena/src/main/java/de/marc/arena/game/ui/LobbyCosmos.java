package de.marc.arena.game.ui;

import de.marc.arena.game.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Der Himmel über der Sternwarte: rotierende Planeten mit Ringen, Monden und Atmosphären-Schein,
 * Planetenmodell im Sternenplatz, Wirbel im Sternentor, Funkelsterne, Nebel, Galaxie, Komet, Wolkenmeer,
 * Polarlicht und Sternschnuppen. Alles sind Item-Displays mit Modellen aus dem Resource Pack und
 * deshalb nur für Spieler mit geladenem Pack sichtbar.
 * <p>
 * Bewegung kostet kaum Pakete: Drehungen werden alle paar Sekunden als neues Ziel geschickt und vom
 * Client weich interpoliert (Monde und Planetenmodell-Arme sind im Modell versetzt und drehen dadurch auf
 * echten Kreisbahnen).
 */
public final class LobbyCosmos {

    public static final String TAG = "mutationsarena_kosmos";
    private static final float FULL = 15;

    private final GameManager manager;
    private final List<Entity> all = new ArrayList<>();
    private final List<Spin> spins = new ArrayList<>();
    private final List<Twinkle> stars = new ArrayList<>();
    private final List<Wave> aurora = new ArrayList<>();
    private final Set<UUID> viewers = new HashSet<>();
    private final Random rnd = new Random(2612);
    private BukkitTask task;
    private long tick;
    private long nextShooting = 60;
    private World world;

    public LobbyCosmos(GameManager manager) { this.manager = manager; }

    // ------------------------------------------------------------------ Aufbau

    public void spawn() {
        stop();
        Location c = marker("sky_center");
        if (c == null) return;
        world = c.getWorld();
        for (Entity e : world.getNearbyEntities(c, 140, 160, 140))
            if (e.getScoreboardTags().contains(TAG)) e.remove();
        all.clear();
        spins.clear();
        stars.clear();
        aurora.clear();
        viewers.clear();

        planets();
        orrery();
        gate();
        deepSky(c);
        clouds(c);
        aurora(c);

        task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 5L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Entity e : all) if (e.isValid()) e.remove();
        all.clear();
    }

    private void planets() {
        planet("sky_giant", "giant", 11f, tilt(0.42, 0.25), 0.035, "gold", "lob_ring_giant", 2.3f);
        moon("sky_giant", "lob_moon_grey", 26f, tilt(0.30, 0.1), 0.055, 0.0);
        moon("sky_giant", "lob_moon_rust", 20f, tilt(-0.25, 0.4), -0.08, 2.0);

        planet("sky_lava", "lava", 6f, tilt(0.2, -0.3), 0.07, "red", null, 0);
        moon("sky_lava", "lob_moon_rust", 12f, tilt(0.5, 0), 0.12, 1.0);

        planet("sky_ice", "ice", 7.5f, tilt(0.95, 0.2), 0.05, "blue", "lob_ring_ice", 2.5f);

        planet("sky_ocean", "ocean", 8.5f, tilt(0.35, 0.1), 0.045, "cyan", null, 0);
        Location o = marker("sky_ocean");
        if (o != null) spin(item(o, "lob_planet_clouds", 8.5f * 1.08f, null), tilt(0.35, 0.1), new Vector3f(0, 1, 0), 0.075, 1.3, 40);
        moon("sky_ocean", "lob_moon_frost", 16f, tilt(0.2, -0.2), 0.09, 3.0);

        planet("sky_crystal", "crystal", 6f, tilt(-0.5, 0.3), 0.06, "violet", "lob_ring_crystal", 2.4f);

        planet("sky_moon", "moon", 10f, tilt(0.1, 0.0), 0.012, "white", null, 0);
    }

    private void planet(String marker, String kind, float scale, Quaternionf tilt, double speed, String halo, String ring, float ringFactor) {
        Location at = marker(marker);
        if (at == null) return;
        spin(item(at, "lob_planet_" + kind, scale, null), tilt, new Vector3f(0, 1, 0), speed, rnd.nextDouble() * 6, 40);
        if (ring != null) {
            ItemDisplay r = item(at, ring, scale * ringFactor, null);
            set(r, new Vector3f(), new Quaternionf(tilt), scale * ringFactor, 0);
        }
        // Atmosphären-Schein: innerer, transparenter Bereich = 0,58 des Radius → passend zur Planetengröße
        item(at, "lob_halo_" + halo, scale / 0.56f, Display.Billboard.CENTER);
    }

    private void moon(String marker, String model, float scale, Quaternionf tilt, double speed, double phase) {
        Location at = marker(marker);
        if (at == null) return;
        spin(item(at, model, scale, null), tilt, new Vector3f(0, 1, 0), speed, phase, 40);
    }

    private void orrery() {
        Location at = marker("sky_orrery");
        if (at == null) return;
        spin(item(at, "lob_orrery_sun", 1.9f, null), new Quaternionf(), new Vector3f(0, 1, 0), 0.4, 0, 20);
        String[] keys = {"a", "b", "c", "d", "e"};
        double[] periods = {14, 22, 33, 52, 80};
        for (int i = 0; i < keys.length; i++)
            spin(item(at, "lob_orrery_" + keys[i], 8f, null), new Quaternionf(), new Vector3f(0, 1, 0), Math.PI * 2 / periods[i], i * 1.3, 20);
        ItemDisplay orbits = item(at, "lob_orbits", 6.67f, null);
        set(orbits, new Vector3f(0, -2.3f, 0), new Quaternionf(), 6.67f, 0);
    }

    private void gate() {
        List<Location> vs = new ArrayList<>(((de.marc.arena.arena.ArenaManager) manager.arenas()).lobbyMarkers(0, "sky_vortex"));
        vs.addAll(((de.marc.arena.arena.ArenaManager) manager.arenas()).lobbyMarkers(1, "sky_vortex"));
        for (Location v : vs) {
            Location at = v.clone().add(0, 0.5, 0.5);
            spin(item(at, "lob_vortex_a", 3.7f, null), new Quaternionf(), new Vector3f(0, 0, 1), 1.5, 0, 20);
            spin(item(at, "lob_vortex_b", 3.1f, null), new Quaternionf(), new Vector3f(0, 0, 1), -2.1, 1, 20);
        }
        Location k = marker("sky_constellation");
        if (k != null) {
            ItemDisplay d = item(k, "lob_constellation", 4.2f, null);
            set(d, new Vector3f(), new Quaternionf().rotateY((float) (Math.PI / 2)), 4.2f, 0);
            stars.add(new Twinkle(d, 4.2f, new Quaternionf().rotateY((float) (Math.PI / 2))));
        }
        Location lens = marker("sky_lens");
        if (lens != null) item(lens, "lob_halo_white", 1.8f, Display.Billboard.CENTER);
    }

    private void deepSky(Location c) {
        // Funkelsterne auf einer Kuppel (waagrecht höchstens ~78 Blöcke weit, damit sie in Sichtweite bleiben)
        String[] kinds = {"white", "white", "white", "blue", "blue", "gold", "pink", "dot", "dot"};
        for (int i = 0; i < 170; i++) {
            double az = rnd.nextDouble() * Math.PI * 2;
            double el = Math.toRadians(14 + Math.pow(rnd.nextDouble(), 0.8) * 72);
            double d = 72 + rnd.nextDouble() * 14;
            double h = Math.min(78, Math.cos(el) * d);
            double y = Math.sin(el) * d;
            Location at = c.clone().add(Math.cos(az) * h, y, Math.sin(az) * h);
            String k = kinds[rnd.nextInt(kinds.length)];
            float s = (float) (k.equals("dot") ? 0.5 + rnd.nextDouble() * 0.5 : 0.55 + Math.pow(rnd.nextDouble(), 2.5) * 1.4);
            ItemDisplay e = item(at, "lob_star_" + k, s, Display.Billboard.CENTER);
            stars.add(new Twinkle(e, s, new Quaternionf()));
        }
        // Nebel, Galaxie, Komet
        item(c.clone().add(-62, 50, -40), "lob_nebula_a", 34f, Display.Billboard.CENTER);
        item(c.clone().add(55, 62, 45), "lob_nebula_b", 30f, Display.Billboard.CENTER);
        item(c.clone().add(12, 80, -58), "lob_nebula_c", 28f, Display.Billboard.CENTER);
        item(c.clone().add(-62, 34, 40), "lob_nebula_b", 22f, Display.Billboard.CENTER);
        ItemDisplay gal = item(c.clone().add(-24, 86, 22), "lob_galaxy", 20f, null);
        spin(gal, new Quaternionf().rotateX((float) (Math.PI / 2)), new Vector3f(0, 0, 1), 0.02, 0, 60);
        Location cometAt = c.clone().add(70, 40, -22);
        Vector3f toCenter = new Vector3f(-70, -30, 22).normalize();
        Quaternionf face = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), toCenter).rotateZ(0.45f);
        ItemDisplay comet = item(cometAt, "lob_comet", 16f, null);
        set(comet, new Vector3f(), face, 16f, 0);
    }

    private void clouds(Location c) {
        Random r = new Random(77);
        for (int gx = -96; gx <= 96; gx += 11)
            for (int gz = -96; gz <= 96; gz += 11) {
                double x = gx + (r.nextDouble() - 0.5) * 8, z = gz + (r.nextDouble() - 0.5) * 8;
                double d = Math.sqrt(x * x + z * z);
                if (d < 30 || d > 98) continue;
                double y = -25 - r.nextDouble() * 6 + Math.sin(x * 0.07) * 1.5;
                float s = (float) (5.5 + r.nextDouble() * 4);
                ItemDisplay e = item(c.clone().add(x, y, z), "lob_cloud_" + r.nextInt(4), s, null);
                set(e, new Vector3f(), new Quaternionf().rotateY((float) (r.nextDouble() * Math.PI * 2)), s, 0);
            }
        // einzelne höhere Schleier dicht an der Insel
        for (int i = 0; i < 14; i++) {
            double a = i / 14.0 * Math.PI * 2 + 0.3, d = 42 + r.nextDouble() * 14;
            float s = (float) (3.5 + r.nextDouble() * 2.5);
            ItemDisplay e = item(c.clone().add(Math.cos(a) * d, -10 - r.nextDouble() * 8, Math.sin(a) * d), "lob_cloud_" + r.nextInt(4), s, null);
            set(e, new Vector3f(), new Quaternionf().rotateY((float) (r.nextDouble() * Math.PI * 2)), s, 0);
        }
    }

    private void aurora(Location c) {
        // Bogen im Süden hinter dem Sternentor (dort stehen keine Planeten); jede Bahn zeigt zur Mitte
        int n = 13;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(48 + i * (84.0 / (n - 1)));       // 48°..132° (Süden = +z)
            double r = 74 + Math.sin(i * 0.9) * 3;
            Location at = c.clone().add(Math.cos(a) * r, 30 + Math.sin(i * 1.7) * 3, Math.sin(a) * r);
            float yaw = (float) (-a - Math.PI / 2);   // Ebene (Normale +z) zur Mitte drehen
            ItemDisplay e = item(at, "lob_aurora", 14f, null);
            Quaternionf q = new Quaternionf().rotateY(yaw);
            set(e, new Vector3f(), q, new Vector3f(7, 14, 14), 0);
            aurora.add(new Wave(e, yaw, i * 0.7));
        }
    }

    // ------------------------------------------------------------------ Takt

    private void tick() {
        tick++;
        if (tick % 20 == 1) syncViewers();
        if (viewers.isEmpty()) return;
        for (Spin s : spins) if (tick % s.every == 0) s.update(tick);
        if (tick % 4 == 0 && !stars.isEmpty())
            for (int k = 0; k < 5; k++) stars.get(rnd.nextInt(stars.size())).flicker(rnd);
        if (tick % 60 == 0) for (Wave w : aurora) w.update(tick, rnd);
        if (tick >= nextShooting) {
            shootingStar();
            nextShooting = tick + 70 + rnd.nextInt(130);
        }
    }

    /** Displays nur Spielern mit geladenem Resource Pack zeigen. */
    private void syncViewers() {
        if (world == null) return;
        Set<UUID> now = new HashSet<>();
        for (Player p : world.getPlayers()) {
            if (!Screen.pack(p)) continue;
            now.add(p.getUniqueId());
            if (viewers.add(p.getUniqueId())) for (Entity e : all) if (e.isValid()) p.showEntity(manager.plugin(), e);
        }
        for (UUID id : new ArrayList<>(viewers)) {
            if (now.contains(id)) continue;
            viewers.remove(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) for (Entity e : all) if (e.isValid()) p.hideEntity(manager.plugin(), e);
        }
    }

    private void shootingStar() {
        Location c = marker("sky_center");
        if (c == null) return;
        double a = rnd.nextDouble() * Math.PI * 2, r = 40 + rnd.nextDouble() * 25;
        Location start = c.clone().add(Math.cos(a) * r, 48 + rnd.nextDouble() * 28, Math.sin(a) * r);
        double side = rnd.nextBoolean() ? 1 : -1;
        Vector3f dir = new Vector3f((float) (-Math.sin(a) * side), -0.32f - rnd.nextFloat() * 0.2f, (float) (Math.cos(a) * side)).normalize();
        float len = 34 + rnd.nextFloat() * 16;
        Location end = start.clone().add(dir.x * len, dir.y * len, dir.z * len);
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(1, 0, 0), dir);
        float s = 2.2f + rnd.nextFloat();
        ItemDisplay e = item(start, "lob_streak", s, null);
        set(e, new Vector3f(), q, s, 0);
        e.setTeleportDuration(16);
        for (UUID id : viewers) { Player p = Bukkit.getPlayer(id); if (p != null) p.showEntity(manager.plugin(), e); }
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> { if (e.isValid()) e.teleport(end); }, 2L);
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> { if (e.isValid()) set(e, new Vector3f(), q, 0.01f, 6); }, 13L);
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> { e.remove(); all.remove(e); }, 22L);
    }

    // ------------------------------------------------------------------ Hilfen

    private Location marker(String name) {
        List<Location> l = ((de.marc.arena.arena.ArenaManager) manager.arenas()).lobbyMarkers(0, name);
        return l.isEmpty() ? null : l.get(0);
    }

    private static Quaternionf tilt(double x, double z) { return new Quaternionf().rotateZ((float) z).rotateX((float) x); }

    private ItemDisplay item(Location at, String model, float scale, Display.Billboard bb) {
        ItemStack st = new ItemStack(Material.PAPER);
        ItemMeta im = st.getItemMeta();
        im.setItemModel(new NamespacedKey("mutationsarena", model));
        st.setItemMeta(im);
        ItemDisplay d = at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setVisibleByDefault(false);
            e.setPersistent(false);
            e.addScoreboardTag(TAG);
            e.setItemStack(st);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setBrightness(new Display.Brightness((int) FULL, (int) FULL));
            e.setViewRange(8f);
            e.setShadowRadius(0);
            if (bb != null) e.setBillboard(bb);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
        });
        all.add(d);
        return d;
    }

    private static void set(ItemDisplay e, Vector3f t, Quaternionf q, float scale, int duration) {
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(duration);
        e.setTransformation(new Transformation(t, q, new Vector3f(scale, scale, scale), new Quaternionf()));
    }

    private static void set(ItemDisplay e, Vector3f t, Quaternionf q, Vector3f scale, int duration) {
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(duration);
        e.setTransformation(new Transformation(t, q, scale, new Quaternionf()));
    }

    private void spin(ItemDisplay e, Quaternionf tilt, Vector3f axis, double speed, double phase, int every) {
        float s = e.getTransformation().getScale().x;
        Spin sp = new Spin(e, tilt, axis, speed, phase, every, s);
        spins.add(sp);
        set(e, new Vector3f(), sp.at(0), s, 0);
    }

    // ------------------------------------------------------------------ Bewegungsarten

    /** Gleichmäßige Drehung um eine (gekippte) Achse; jede Stufe < 180°, damit die Interpolation den kurzen Weg nimmt. */
    private record Spin(ItemDisplay e, Quaternionf tilt, Vector3f axis, double speed, double phase, int every, float scale) {
        Quaternionf at(long t) {
            float ang = (float) (phase + speed * t / 20.0);
            return new Quaternionf(tilt).mul(new Quaternionf().rotationAxis(ang, axis.x, axis.y, axis.z));
        }

        void update(long t) {
            if (!e.isValid()) return;
            set(e, new Vector3f(), at(t + every), scale, every);
        }
    }

    /** Funkeln: kurz größer/kleiner werden. */
    private record Twinkle(ItemDisplay e, float base, Quaternionf rot) {
        void flicker(Random r) {
            if (!e.isValid()) return;
            float f = 0.55f + r.nextFloat() * 0.8f;
            set(e, new Vector3f(), rot, base * f, 8 + r.nextInt(14));
        }
    }

    /** Polarlicht-Bahn: wiegt sich, streckt sich und hebt sich leicht. */
    private record Wave(ItemDisplay e, float yaw, double phase) {
        void update(long t, Random r) {
            if (!e.isValid()) return;
            double k = t / 60.0 + phase;
            float sway = (float) (Math.sin(k * 0.9) * 0.16 + (r.nextFloat() - 0.5f) * 0.08);
            float lean = (float) (Math.sin(k * 0.6 + 1) * 0.10);
            float sy = (float) (14 * (0.85 + 0.3 * (0.5 + 0.5 * Math.sin(k * 1.3))));
            float sx = (float) (7 * (0.9 + 0.25 * r.nextFloat()));
            Quaternionf q = new Quaternionf().rotateY(yaw + sway).rotateX(lean);
            set(e, new Vector3f(0, (float) Math.sin(k) * 1.5f, 0), q, new Vector3f(sx, sy, 14), 60);
        }
    }
}
