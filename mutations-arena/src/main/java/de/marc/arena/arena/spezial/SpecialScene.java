package de.marc.arena.arena.spezial;

import de.marc.arena.arena.SlotInstance;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.event.ArenaEvent;
import io.papermc.paper.entity.TeleportFlag;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Kulisse einer Special-Arena (Rundhimmel, bewegte Teile, Musik) und ihr Intro: eine Kamerafahrt mit Schriftzug, bei der
 * die Spieler durch ein unsichtbares Display schauen. Alle Bewegungen schickt der Server nur als Ziele, der Client
 * rechnet die Bilder dazwischen selbst – deshalb läuft es mit voller Bildrate.
 *
 * <p>Koordinaten wie im Entwurf (tools/spezial/scenes.js): Arenaboden bei y = 0, das ist ein Block unter den Füßen.
 */
public final class SpecialScene {

    static final String TAG = "mutationsarena_spezial";
    /** Schwarzbild vor dem Intro, in dem die Chunks beim Client ankommen. */
    private static final int PRE = 40;
    /** So viele Ticks vor dem Start müssen die Chunks da sein (der Client baut sie dann noch auf). */
    private static final int READY = 12;
    /** Gleitzeit der Kamera in Ticks: glättet die Fahrt und überbrückt verspätete Pakete. */
    private static final int CAM = 6;
    private static final float SIN = 0.38268343f;
    private static final Quaternionf HALF = new Quaternionf().rotateY((float) Math.PI);
    private static final double TAU = Math.PI * 2;

    private final SlotInstance arena;
    private final String id, key;
    private final SceneData data;
    private final Film film;
    private final double ox, oy, oz;
    private final List<Part> parts = new ArrayList<>();
    private final List<Entity> all = new ArrayList<>();
    private final Map<UUID, Set<UUID>> shown = new HashMap<>();
    private final Map<UUID, Integer> music = new HashMap<>();
    private final Random rnd = new Random(7);
    private BukkitTask task;
    private int tick, idle;

    private boolean intro, combatEvents;
    private int introAt, held;
    private final Set<UUID> watchers = new LinkedHashSet<>();
    private Runnable done;
    private ItemDisplay camera;
    private TitleFx title;
    private double stageZ, centerZ;
    private float yaw;
    private final List<Entity> riders = new ArrayList<>();
    private final Map<Block, BlockData> lightsOff = new HashMap<>();
    private List<int[]> lights = List.of();

    public SpecialScene(SlotInstance arena) {
        this.arena = arena;
        this.id = arena.type().id();
        this.film = Film.of(id);
        this.key = film != null ? film.key : switch (id) {
            case "ereignishorizont" -> "loch"; case "himmelswal" -> "wal"; case "mitternachtsexpress" -> "zug";
            case "blutmond-kathedrale" -> "kath"; default -> "titan";
        };
        this.data = SceneData.of(id);
        // die neueren Entwürfe haben ihren Boden bei y = 0 oben auf dem Block, die ersten fünf einen Block tiefer
        Location o = arena.rel(0, film != null ? 0 : -1, 0);
        ox = o.getX(); oy = o.getY(); oz = o.getZ();
    }

    /** Statt der Feuerwand bricht der Boden am Rand weg. */
    public boolean crumblingEdge() { return key.equals("loch"); }

    /** Statt der Feuerwand klappen die Straßen am Rand hoch (zeichnet TiltRule). */
    public boolean foldingEdge() { return key.equals("kip"); }

    private Location at(double x, double y, double z) { return new Location(arena.world(), ox + x, oy + y, oz + stageZ + z); }

    // ------------------------------------------------------------------ Bausteine

    private static final class Pose {
        final Vector3f pos = new Vector3f(), scale = new Vector3f(1);
        final Quaternionf rot = new Quaternionf();
        int light = 15;
        /** Ändert sich die Zahl, springt das Teil (Bewegung beginnt von vorn). */
        long cycle;
        /** Vorausberechnung: die laufende Runde weiterführen, statt schon in die nächste zu springen. */
        boolean hold;
        /** Fortschritt einer Schleife (0..1, beim Vorausrechnen auch etwas darüber). */
        double loop(double raw) { if (!hold) cycle = (long) Math.floor(raw); return raw - cycle; }
        Pose pos(double x, double y, double z) { pos.set((float) x, (float) y, (float) z); return this; }
        Pose size(double s) { scale.set((float) s); return this; }
    }

    private interface Motion { void at(double t, double it, Pose p); }

    private final class Part {
        final Display d;
        final Motion m;
        final int every, phase, dur;
        final Vector3f anchor;
        final Pose p = new Pose();
        long cycle;
        int light = 15;
        Transformation last;

        Part(Display d, Vector3f anchor, int every, int dur, int phase, Motion m) {
            this.d = d; this.anchor = anchor; this.every = every; this.dur = dur; this.phase = phase; this.m = m;
        }

        void apply(int ahead, int dur) {
            p.rot.identity();
            p.scale.set(1);
            p.light = 15;
            p.cycle = cycle;
            p.hold = true;
            m.at((tick + ahead) / 20.0, it(ahead), p);
            p.hold = false;
            Vector3f t = new Vector3f(p.pos).sub(anchor);
            if (d instanceof BlockDisplay) t.sub(new Vector3f(p.scale).mul(.5f).rotate(p.rot));
            // steht das Teil schon richtig, nichts senden: der Client würde sonst seine letzte Bewegung noch einmal abspielen
            if (dur > 0 && last != null && p.light == light && last.getTranslation().equals(t, 1e-4f)
                    && last.getScale().equals(p.scale, 1e-4f) && last.getLeftRotation().equals(p.rot, 1e-5f)) return;
            last = new Transformation(t, new Quaternionf(p.rot), new Vector3f(p.scale), d instanceof ItemDisplay ? HALF : new Quaternionf());
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(dur);
            d.setTransformation(last);
            if (p.light != light) { light = p.light; d.setBrightness(new Display.Brightness(light, 0)); }
        }

        void tick() {
            if (every <= 0 || Math.floorMod(tick + phase, every) != 0) return;
            long before = cycle;
            p.cycle = 0;
            m.at(tick / 20.0, it(0), p);
            cycle = p.cycle;
            apply(cycle != before ? 0 : dur, cycle != before ? 0 : dur);
        }
    }

    /** Ziele liegen doppelt so weit voraus wie der Abstand zum nächsten: kommt eines zu spät an, läuft die Bewegung einfach weiter. */
    private static int glide(int every) { return every * 2; }

    /** Zeit im Intro in Sekunden, danach sehr groß. */
    private double it(int ahead) { return intro ? (tick + ahead - introAt) / 20.0 : 99; }

    private static ItemStack item(String model) {
        ItemStack st = new ItemStack(Material.PAPER);
        st.editMeta(m -> m.setItemModel(new NamespacedKey("mutationsarena", "spz_" + model)));
        return st;
    }

    private Display spawnItem(Location l, String model) {
        ItemStack st = item(model);
        return l.getWorld().spawn(l, ItemDisplay.class, d -> {
            d.setItemStack(st);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            base(d);
        });
    }

    private void base(Display d) {
        d.setBrightness(new Display.Brightness(15, 15));
        d.setViewRange(8);
        d.setPersistent(false);
        d.setVisibleByDefault(false);
        d.addScoreboardTag(TAG);
    }

    private Part part(Display d, Vector3f anchor, int every, int dur, int phase, Motion m) {
        Part p = new Part(d, anchor, every, dur, phase, m);
        m.at(tick / 20.0, it(0), p.p);
        p.cycle = p.p.cycle;
        p.apply(0, 0);
        parts.add(p);
        all.add(d);
        return p;
    }

    private Part model(String model, int every, Motion m) { return model(model, every, 0, m); }

    /** Modell; der Maßstab des Modells ist schon eingerechnet (1 = Blockgröße). */
    private Part model(String model, int every, int phase, Motion m) {
        float s = SceneData.scale(model);
        return part(spawnItem(at(0, 0, 0), model), new Vector3f(), every, glide(every), phase, (t, it, p) -> { m.at(t, it, p); p.scale.mul(s); });
    }

    /** Fläche (Breite w, Höhe h), Bild zeigt zur gedrehten +z-Seite. */
    private Part panel(String tex, int every, int phase, double w, double h, Motion m) {
        return part(spawnItem(at(0, 0, 0), tex), new Vector3f(), every, glide(every), phase, (t, it, p) -> {
            m.at(t, it, p);
            p.scale.mul((float) (w / 3), (float) (h / 3 / SIN), 1);
            p.scale.z = 1e-4f;
        });
    }

    private Part cube(Material mat, int every, int phase, Motion m) {
        BlockDisplay d = arena.world().spawn(at(0, 0, 0), BlockDisplay.class, e -> { e.setBlock(mat.createBlockData()); base(e); });
        return part(d, new Vector3f(), every, glide(every), phase, m);
    }

    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private static double step(double a, double b, double x) { double t = clamp((x - a) / (b - a)); return t * t * (3 - 2 * t); }
    private static double mix(double a, double b, double t) { return a + (b - a) * t; }
    private static int light(double k) { return (int) Math.round(15 * clamp(k)); }

    // ------------------------------------------------------------------ Aufbau

    private double radius() { return film != null ? film.skyRadius : switch (key) { case "loch" -> 140; case "kath" -> 110; case "titan" -> 128; default -> 100; }; }

    /** Rundhimmel aus zwölf Wänden, Decke und Boden. Im Intro fährt er mit der Kamera mit. */
    private void dome() {
        dome("");
        if (intro && film != null && film.evening > 0) dome("a_");
    }

    private void dome(String kind) {
        double r = radius(), w = 2 * r * Math.tan(Math.PI / 12), cap = 2 * r / Math.cos(Math.PI / 12);
        Location l = intro ? camera.getLocation() : at(0, 12, 0);
        l.setYaw(0);
        l.setPitch(0);
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6;
            sky(l, key + "_himmel_" + kind + k, new Vector3f((float) (Math.sin(a) * r), 0, (float) (-Math.cos(a) * r)), new Quaternionf().rotateY((float) -a),
                    new Vector3f((float) (w / 3 * 1.002), (float) (2 * r / 3 / SIN), 1e-4f));
        }
        // Decke und Boden näher heran (gleicher Blickwinkel): ihre fernen Ecken lägen sonst im Nebel des Clients.
        // Dahinter eine etwas größere, damit beim Herumlaufen keine Lücke zur Wand entsteht.
        for (int i = 0; i < (intro ? 1 : 2); i++) {
            double f = 78 / (cap / 2), k = i == 0 ? 1 : 1.24, h = r * f + i;
            float c = (float) (cap * f * k / 3), cz = (float) (cap * f * k / 3 / Math.cos(Math.PI / 8));
            sky(l, key + "_himmel_" + kind + (i == 0 ? "o" : "oo"), new Vector3f(0, (float) h, 0), new Quaternionf(), new Vector3f(c, 1e-4f, -cz));
            sky(l, key + "_himmel_" + kind + (i == 0 ? "u" : "uu"), new Vector3f(0, (float) -h, 0), new Quaternionf(), new Vector3f(c, 1e-4f, cz));
        }
    }

    private void sky(Location l, String tex, Vector3f pos, Quaternionf rot, Vector3f scale) {
        Display d = spawnItem(l, tex);
        d.setTransformation(new Transformation(pos, rot, scale, new Quaternionf(HALF)));
        all.add(d);
        boolean dusk = tex.contains("_himmel_a_");
        // der Nachthimmel wartet unsichtbar, bis der Abendhimmel im Blitz verschwindet
        if (film != null) skies.add(new Sky(d, pos, rot, scale, tex, dusk));
        if (intro && film != null && film.evening > 0 && !dusk) d.setTransformation(new Transformation(pos, rot, new Vector3f(), new Quaternionf(HALF)));
        if (intro) riders.add(d);
    }

    /** Leuchtfläche, die wie der Himmel unendlich weit weg wirkt (Richtung dir vom Betrachter, Abstand dist). */
    private Part far(String tex, double dirX, double dirY, double dist, double w, double h, double roll, int every, Motion m) {
        double len = Math.sqrt(dirX * dirX + dirY * dirY + 1);
        float x = (float) (dirX / len * dist), y = (float) (dirY / len * dist), z = (float) (-dist / len);
        Quaternionf rot = new Quaternionf().rotateY((float) -Math.atan2(dirX, 1)).rotateX((float) Math.atan2(dirY, 1)).rotateZ((float) roll);
        Location l = intro ? camera.getLocation() : at(0, 12, 0);
        l.setYaw(0);
        l.setPitch(0);
        Part p = part(spawnItem(l, tex), new Vector3f(), every, glide(every), 0, (t, it, o) -> {
            m.at(t, it, o);
            o.pos.set(x, y, z);
            o.rot.set(rot);
            o.scale.mul((float) (w / 3), (float) (h / 3 / SIN), 1);
            o.scale.z = 1e-4f;
        });
        if (intro) riders.add(p.d);
        return p;
    }

    private void build() {
        dome();
        if (film != null) { filmStart(); return; }
        switch (key) {
            case "loch" -> hole();
            case "wal" -> whale();
            case "zug" -> train();
            case "kath" -> cathedral();
            default -> titan();
        }
    }

    private boolean suction;
    /** Während „Sog“ stürzen die Trümmer schneller ins Loch. */
    public void suction(boolean on) { suction = on; }
    private double dustT;

    private void hole() {
        double d = 95, w = d * 2.4;
        int ev = intro ? 2 : 0;
        far("loch_glanz", 0, .2, d + 2, d * 1.9, d * 1.9, 0, ev, (t, it, p) -> { double k = step(1.0, 3.4, it); p.size(mix(.02, .92, step(.4, 3.2, it))); p.light = light(k * .8); if (k <= 0) p.size(.0001); });
        far("loch_kern", 0, .2, d, w, w * 160 / 288, -.17, ev, (t, it, p) -> { p.size(mix(.02, .92, step(.4, 3.2, it))); p.light = light(step(1.0, 3.4, it)); });
        model("loch_ring", 10, (t, it, p) -> {
            p.pos(.5, 4.5, 2.5).rot.rotateX(.32f).rotateY((float) (.35 + Math.sin(t * .07) * .12)).rotateZ((float) (t * .035));
            p.light = light(mix(.25, 1, step(1.6, 4.0, it)));
        });
        double[][] isl = new double[7][];
        for (int k = 0; k < 7; k++) {
            double a = -Math.PI / 2 + (k - 3) * .62 + .2;
            isl[k] = new double[]{Math.cos(a) * (44 + k * 4), 3 + rnd.nextDouble() * 20, Math.sin(a) * (40 + k * 5), rnd.nextDouble() * 9};
            double[] o = isl[k];
            int i = k;
            model("loch_insel_" + k, 10, k, (t, it, p) -> {
                p.pos(o[0], o[1] + Math.sin(t * .4 + o[3]) * 1.2, o[2]);
                p.rot.rotateX((float) (Math.sin(t * .1 + i) * .15)).rotateY((float) (t * .02 * (i % 2 == 1 ? 1 : -1) + i)).rotateZ((float) (.12 * Math.sin(i * 3)));
                p.light = light(mix(.25, 1, step(1.6, 4.0, it)));
            });
        }
        // Trümmer spiralen ins Loch
        String[] names = {"end_stone_bricks", "smooth_basalt", "quartz_bricks", "obsidian", "end_stone_bricks", "quartz_bricks", "gold_block", "smooth_basalt", "magma"};
        double[] h = {0, 12 + .2 / Math.sqrt(1.04) * 80, -78};
        for (int i = 0; i < 110; i++) {
            double s0 = rnd.nextDouble(), s1 = rnd.nextDouble(), s2 = rnd.nextDouble(), s3 = rnd.nextDouble();
            int n = i;
            model("loch_stein_" + names[i % names.length], 6, i, (t, it, p) -> {
                double raw = s0 + (dustT + (t - tick / 20.0) * dustSpeed(it)) * (.016 + .016 * s3), k = p.loop(raw), e = k * k, a = s1 * TAU + k * 5, r = mix(28 + s2 * 12, 2, Math.pow(k, 1.5));
                p.pos(mix(0, h[0], e) + Math.cos(a) * r, mix(-12 + s3 * 30, h[1], e) + Math.sin(a * 1.3) * r * .3, mix(0, h[2], e) + Math.sin(a) * r * (1 - e));
                p.rot.rotateXYZ((float) (t * s1 + n), (float) (t * s2), n);
                p.size((.25 + s2 * 1.3) * (1 - e * .75) * Math.min(1, k * 12) * Math.max(0, Math.min(1, (1 - k) * 20)) + .001);
            });
        }
    }

    private double dustSpeed(double it) { return suction ? 5 : it < 4 ? 2.2 : 1; }

    /** Bewegung des Wals im Intro: aus den Wolken auftauchen, überschwingen, in die Waagerechte legen. */
    private void whalePose(double t, double it, Pose p) {
        if (!intro) { p.pos(0, 0, 0); return; }
        double up = mix(-165, 0, step(.7, 3.5, it)) + 16 * step(2.6, 3.7, it) * (1 - step(3.7, 6.2, it));
        p.pos(0, Math.sin(t * .75) * 1.3 + up, 0);
        p.rot.rotateX((float) (mix(.75, 0, step(2.2, 5.0, it)) + Math.sin(t * .75 + .7) * .016)).rotateZ((float) (Math.sin(t * .3) * .02 + .2 * step(1, 3, it) * (1 - step(3, 5.5, it))));
    }

    private void whale() {
        int ev = intro ? 2 : 5;
        if (intro) model("wal_koerper", 2, this::whalePose);
        for (int s : new int[]{-1, 1})
            model(s < 0 ? "wal_flosse_r" : "wal_flosse_l", ev, (t, it, p) -> {
                whalePose(t, it, p);
                p.pos.add(new Vector3f(s * 17, -20, -18).rotate(p.rot));
                p.rot.rotateZ((float) (s * (-.12 + Math.sin(t * .75 - .5) * .3)));
            });
        model("wal_fluke", ev, (t, it, p) -> {
            whalePose(t, it, p);
            p.pos.add(new Vector3f(0, -7.5f, 46).rotate(p.rot));
            p.rot.rotateX((float) (Math.sin(t * .75 - 1.1) * .22));
        });
        double[][] calf = {{-120, 14, -90, .3}, {135, -8, -60, .36}, {-95, -22, 80, .24}};
        for (int i = 0; i < 3; i++) {
            double[] c = calf[i];
            int n = i;
            model("wal_kalb", 20, i * 7, (t, it, p) -> {
                double f = 86 / Math.hypot(c[0], c[2]);
                p.pos(c[0] * f, (c[1] - 12) * f + 12 + Math.sin(t * .6 + n * 2) * 1.2, c[2] * f).size(c[3] * 2 * f);
                p.rot.rotateY((float) (Math.sin(t * .1 + n) * .1)).rotateX((float) (Math.sin(t * .6 + n * 2 + 1.2) * .05));
            });
        }
        // Wolkendecke direkt unter dem Wal (verdeckt im Intro das Auftauchen)
        model("wal_wolken", 0, (t, it, p) -> p.pos(0, intro ? -98 : -84, -10).size(3));
    }

    /** Landschaft: acht Stücke von je 32 Blöcken laufen als Band am Zug vorbei. */
    private static final double SPEED = 256 / 120.0;
    /** So lange steht ein umgesetztes Stück hinter der Himmelswand still, bis es wieder ins Band einfädelt. */
    private static final int LAND_WAIT = 7;
    private final List<Land> lands = new ArrayList<>();
    private int landSync;

    private static final class Land {
        final Display d;
        final float scale;
        final int off;
        long lap;
        int go = -1;
        Land(Display d, float scale, int off) { this.d = d; this.scale = scale; this.off = off; }
        double z(double tk) { return SPEED * tk + off - 256.0 * lap; }
    }

    private double landCenter() { return intro ? camera.getZ() - oz - stageZ : 0; }

    private void land(Land l, double z, int dur) {
        l.d.setInterpolationDelay(0);
        l.d.setInterpolationDuration(dur);
        l.d.setTransformation(new Transformation(new Vector3f(0, 0, (float) (z - centerZ)), new Quaternionf(), new Vector3f(l.scale), HALF));
    }

    /**
     * Alle Stücke bekommen ihre Ziele im selben Tick und fahren gleich schnell, dadurch bleiben sie immer Kante an Kante.
     * Umgesetzt wird nur, was hinter der Himmelswand (100 Blöcke um den Betrachter) liegt.
     */
    private void moveLand() {
        double c = landCenter();
        // Wer die Stücke erst unterwegs geladen hat, sieht sie versetzt: noch im Schwarzbild alle gemeinsam ausrichten
        if (tick == landSync) for (Land l : lands) { land(l, l.z(tick + 3), 0); l.go = tick + 3; }
        for (Land l : lands) {
            double z = l.z(tick);
            long lap = l.lap;
            if (z > c + 118) l.lap++; else if (z < c - 142) l.lap--;
            if (l.lap != lap) { land(l, l.z(tick + LAND_WAIT), 0); l.go = tick + LAND_WAIT; continue; }
            if (tick < l.go) continue;
            if (tick == l.go || tick % 10 == 0) land(l, l.z(tick + 20), 20);
        }
    }

    private void train() {
        double c = landCenter();
        for (int j = 0; j < 8; j++) {
            String m = "zug_land_" + j % 4;
            Land l = new Land(spawnItem(at(0, 0, centerZ), m), SceneData.scale(m), j * 32);
            l.lap = (long) Math.floor((SPEED * tick + l.off - (c - 138)) / 256);
            land(l, l.z(tick + 3), 0);
            l.go = tick + 3;
            lands.add(l);
            all.add(l.d);
        }
        double[][] loco = {{-6, -66}, {6, -58}};
        int w = 0;
        for (double[] l : loco) for (int s : new int[]{-1, 1}) for (int z : new int[]{5, 11, 17})
            model("zug_rad", 2, w++, (t, it, p) -> {
                p.pos(l[0] + s * 4.6 + .5, -6.9 + .5, l[1] + z + .5).size(.4);
                p.rot.rotateY((float) (Math.PI / 2)).rotateZ((float) (-t * 7));
            });
        for (double[] l : loco) { // Scheinwerfer: Lichtkegel waagerecht und senkrecht, dazu ein Schein an der Lampe
            for (int side = -1; side <= 1; side += 2) {
                float f = side;
                part(spawnItem(at(0, 0, 0), "zug_kegel"), new Vector3f(), 0, 0, 0, (t, it, p) -> {
                    p.pos(l[0] + .5, -.5, l[1] - 1 - 24);
                    p.rot.rotateX(-.05f);
                    p.scale.set(f * 30 / 3f, 1e-4f, (float) (-48 / 3f / Math.cos(Math.PI / 8)));
                });
            }
            panel("zug_glanz", 0, 0, 9, 9, (t, it, p) -> p.pos(l[0] + .5, 3, l[1] - .6).rot.rotateY((float) Math.PI));
        }
        for (int i = 0; i < 84; i++) { // Dampf
            double s0 = rnd.nextDouble(), s1 = rnd.nextDouble(), s2 = rnd.nextDouble();
            int b = i % 2;
            boolean ember = i % 9 == 0;
            cube(ember ? Material.MAGMA_BLOCK : i % 3 == 0 ? Material.WHITE_WOOL : Material.LIGHT_GRAY_WOOL, 5, i, (t, it, p) -> {
                double raw = s0 + t * .28, k = p.loop(raw), g = ember ? .16 : .4 + k * 2.6;
                p.pos((b == 1 ? 6 : -6) + .5 + (s1 - .5) * (1 + k * 13), 8 + k * (ember ? 9 : 26) + s2 * 2 * k, (b == 1 ? -54 : -62) + k * 150);
                p.rot.rotateXYZ((float) (s1 * 6 + t), (float) (s2 * 6), 0);
                p.size(Math.max(.001, k > .85 ? g * (1 - k) / .15 : g * Math.min(1, k * 14)));
            });
        }
    }

    private void cathedral() {
        double d = 98, dx = .03, dy = .66;
        int ev = intro ? 2 : 0;
        far("kath_mond", dx, dy, d, d * 1.5, d * 1.5, 0, ev, (t, it, p) -> { double k = step(3.2, 5, it); p.light = light(k); if (k <= 0) p.size(.0001); });
        for (int x : new int[]{-4, 0, 4}) for (int side = 0; side < 2; side++) { // Mondstrahlen durchs offene Dach
            float turn = side * (float) Math.PI;
            panel("kath_strahl", intro ? 2 : 20, 0, x == 0 ? 4 : 3, 62, (t, it, p) -> {
                double k = step(3.2, 5, it);
                p.pos(x * 1.1, 15.5, -11).rot.rotateX(1.13f).rotateY(turn);
                p.light = light(k);
                if (k <= 0) p.size(.0001);
            });
        }
        for (int i = 0; i < 28; i++) {
            int g = i;
            Display dsp = spawnItem(at(0, 0, 0), "kath_fledermaus");
            dsp.setBillboard(Display.Billboard.CENTER);
            // Kugelfläche: Ort über das Display selbst (Billboards drehen auch die Verschiebung mit)
            double a0 = g * 2.4, sp = .5 + g % 5 * .07, r = 16 + g % 9 * 4;
            Part p0 = new Part(dsp, new Vector3f(), 3, 3, i, (t, it, p) -> {
                double f = Math.abs(Math.sin(t * 9 + g));
                p.scale.set((float) (2.4 / 3 * mix(.45, 1, f)), (float) (1.6 / 3 / SIN), 1e-4f);
                if (it < 3) p.scale.set(.0001f);
                p.light = 4;
            });
            p0.apply(0, 0);
            parts.add(p0);
            all.add(dsp);
            dsp.setTeleportDuration(4);
            bats.add(new Bat(dsp, g, a0, sp, r));
        }
    }

    private record Bat(Display d, int g, double a0, double speed, double r) {}
    private final List<Bat> bats = new ArrayList<>();

    private void flyBats() {
        double it = it(3);
        if (it < 3) return;
        for (Bat b : bats) {
            if (Math.floorMod(tick + b.g, 3) != 0) continue;
            double t = (tick + 3) / 20.0, fly = clamp((it - 3.4) / 4), a = b.a0 + t * b.speed, y = 34 + b.g % 7 * 3 + Math.sin(t + b.g) * 3;
            b.d.teleport(at(mix((b.g % 7 - 3) * 1.5, Math.cos(a) * b.r, fly), mix(27 + (b.g % 5 - 2), y, fly), mix(-40 + Math.max(0, Math.min(50, (it - 3) * 40)), Math.sin(a) * b.r - 10, fly)));
        }
    }

    // Titan: Kopf folgt dem Geschehen
    private double lookX, lookZ, headYaw, headPitch = .3;
    private int lookUntil;

    /** Der Titan blickt für einige Ticks auf diesen Ort. */
    public void lookAt(Location l, int ticks) { lookX = l.getX() - ox; lookZ = l.getZ() - oz; lookUntil = tick + ticks; }

    /** Augenhöhe des Titanen in Weltkoordinaten. */
    public Location eyes() { return at(0, 46, -63); }

    private void head(double t, double it, Pose p) {
        double pitch = it < 90 ? mix(-.1, .3, step(4.4, 6.6, it)) : headPitch, y = it < 90 ? Math.sin(t * .22) * .1 * step(7, 9, it) : headYaw;
        p.pos(0, 21, -80).rot.rotateX((float) (pitch + Math.sin(t * .6 + .6) * .012)).rotateY((float) y);
    }

    private void titan() {
        int ev = intro ? 2 : 4;
        model("titan_kopf", ev, this::head);
        model("titan_augen", ev, (t, it, p) -> {
            head(t, it, p);
            p.pos.add(new Vector3f(0, 0, .03f).rotate(p.rot));
            p.light = light(mix(.2, 1, it < 6 ? step(5.4, 5.8, it) : 1));
        });
        for (int s : new int[]{-1, 1}) {
            if (intro) model("titan_lid", 2, (t, it, p) -> {
                head(t, it, p);
                p.pos.add(new Vector3f(s * 8.5f, 28, 15.05f).rotate(p.rot));
                p.scale.y = (float) Math.max(.001, 1 - step(5.35, 5.75, it));
                if (it > 5.75) p.size(.0001);
            });
            panel("titan_glanz", ev, 0, 13, 9, (t, it, p) -> {
                head(t, it, p);
                p.pos.add(new Vector3f(s * 8.5f, 26, 17).rotate(p.rot));
                double k = step(5.4, 5.8, it);
                p.light = light(k);
                if (k <= 0) p.size(.0001); else if (tick < lookUntil) p.size(1.6);
            });
        }
        model("titan_wolken", intro ? 2 : 0, (t, it, p) -> p.pos(0, -62 + sink(it), -30).size(4));
        for (int i = 0; i < 12; i++) {
            int n = i;
            Display d = spawnItem(at(0, 0, 0), "titan_vogel");
            d.setBillboard(Display.Billboard.CENTER);
            d.setTeleportDuration(4);
            Part p0 = new Part(d, new Vector3f(), 3, 3, i, (t, it, p) -> p.scale.set(1f, (float) (2.4 / 3 / SIN * mix(-.4, 1, Math.abs(Math.sin(t * 4 + n)))), 1e-4f));
            p0.apply(0, 0);
            parts.add(p0);
            all.add(d);
            gulls.add(new Bat(d, n, n * .7, .18, 48 + n % 9 * 5));
        }
        if (intro) for (int i = 0; i < 46; i++) { // Steine brechen beim Aufstehen ab
            double s0 = rnd.nextDouble(), a = rnd.nextDouble() * TAU, s2 = rnd.nextDouble(), s3 = rnd.nextDouble();
            int n = i;
            cube(i % 3 == 0 ? Material.MOSSY_COBBLESTONE : i % 3 == 1 ? Material.ANDESITE : Material.STONE, 2, i, (t, it, p) -> {
                double raw = it - 1.6 - s0 * 3, k = Math.max(0, Math.min(4, raw));
                p.pos(Math.cos(a) * 34, 2 - k * k * 9 - s2 * 8, Math.sin(a) * 28).size(raw < 0 || raw > 4 ? .001 : .4 + s3 * 1.8);
                p.rot.rotateXYZ((float) (k * 3 * s0), (float) (k * 2), n);
            });
        }
    }

    private final List<Bat> gulls = new ArrayList<>();

    private void flyGulls() {
        for (Bat b : gulls) {
            if (Math.floorMod(tick + b.g, 3) != 0) continue;
            double a = (tick + 3) / 20.0 * b.speed + b.a0;
            b.d.teleport(at(Math.cos(a) * b.r, 34 + b.g % 6 * 5, Math.sin(a) * b.r - 40));
        }
    }

    /** Beim Titan steigt nicht der Riese, sondern Kamera und Wolken sinken – sieht gleich aus, und die echten Blöcke bleiben stehen. */
    private double sink(double it) { return key.equals("titan") && it < 90 ? 92 * (1 - step(1.0, 4.9, it)) : 0; }

    /** Senkrechter Lichtstrahl auf einen Punkt (vier gekreuzte Flächen), bleibt ticks lang und blendet aus. */
    public void beam(String tex, Location foot, double w, double h, int ticks) {
        List<Part> mine = new ArrayList<>();
        double x = foot.getX() - ox, y = foot.getY() - oy + h / 2, z = foot.getZ() - oz;
        int from = tick;
        for (int k = 0; k < 4; k++) {
            float turn = (float) (Math.PI / 2 * k);
            mine.add(panel(tex, 2, k, w, h, (t, it, p) -> {
                double age = t * 20 - from, a = Math.min(1, age / 4) * clamp((ticks - age) / 8.0);
                p.pos(x, y, z).rot.rotateY(turn);
                p.scale.x = (float) Math.max(.001, a);
                p.light = light(.4 + .6 * a);
            }));
        }
        reveal();
        Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> { for (Part p : mine) { p.d.remove(); all.remove(p.d); parts.remove(p); } }, ticks);
    }

    // ------------------------------------------------------------------ Aufgezeichnete Arenen

    /** Ein Teil des Films; mehrere Displays, wenn helle Seitenflächen einzeln aufgerichtet werden. */
    private static final class Shot {
        Display[] d;
        Film.Model[] m;
        Film.Run run;
        Film.Track track;
        int light = -1, wait, last = -1;
        boolean hidden = true, kick;
        int stage;
        int gone;
        final Vector3f pos = new Vector3f(1e9f), scale = new Vector3f();
        final Quaternionf rot = new Quaternionf();
    }

    private record Sky(Display d, Vector3f pos, Quaternionf rot, Vector3f scale, String tex, boolean dusk) {}

    private boolean night = true;
    private final List<Shot> film_ = new ArrayList<>();
    private final List<Sky> skies = new ArrayList<>();
    private String section = "ruhe";
    private int sectionAt, calmAt, skyLevel;
    private String skyName = "";
    private double dim;
    private final Vector3f fp = new Vector3f(), fs = new Vector3f();
    private final Quaternionf fq = new Quaternionf(), skyTurn = new Quaternionf();

    private static final Quaternionf OVER = new Quaternionf().rotateZ((float) Math.PI);
    private boolean flipped;

    /** Sind gerade alle auf der zweiten, um 180° gedrehten Bühne (Kippstadt)? */
    public boolean flipped() { return flipped; }

    /** Höhe der zweiten Bühne über der ersten. */
    public double stageUp() { return film == null ? 0 : film.stageUp; }

    /** Ort (Entwurfs-Koordinaten) auf der jeweils anderen Bühne: dieselbe Stelle der Welt, nur kopfüber betrachtet. */
    public org.bukkit.util.Vector over(org.bukkit.util.Vector v) {
        boolean up = v.getY() > film.stageUp - 15;
        return new org.bukkit.util.Vector(-v.getX(), up ? film.stageGap - (v.getY() - film.stageUp) : film.stageUp + film.stageGap - v.getY(), v.getZ());
    }

    /** Kulisse zwischen den beiden Bühnen umziehen (gleicher Anblick, um 180° gedreht). */
    public void flip(boolean on) {
        if (film == null || intro || flipped == on) return;
        flipped = on;
        for (Shot s : film_) {
            if (s.stage != 0 || s.d == null || s.hidden) continue;
            fp.set(s.pos); fq.set(s.rot); fs.set(s.scale);
            put(s, 0);
            s.wait = 0; s.kick = true;
        }
        for (Sky k : skies) {
            Vector3f p = new Vector3f(k.pos);
            Quaternionf q = new Quaternionf(k.rot);
            if (on) { p.rotate(OVER); p.y += (float) film.stageUp; q.premul(OVER); }
            k.d.setInterpolationDelay(0);
            k.d.setInterpolationDuration(0);
            k.d.setTransformation(new Transformation(p, q, k.scale, new Quaternionf(HALF)));
        }
    }

    private void filmStart() {
        flipped = false;
        section = intro ? "intro" : "ruhe";
        sectionAt = calmAt = tick;
        skyLevel = 15;
        dim = 0;
        skyTurn.identity();
        skyName = "";
        night = !intro || film.evening <= 0;
        for (Film.Model[] m : film.parts) {
            Shot s = new Shot();
            s.m = m;
            s.stage = film.stage[film_.size()];
            film_.add(s);
        }
        filmTick();
    }

    /** Läuft die Arena als Film? Dann spielen die Ereignisse ihren eigenen Abschnitt ab. */
    public boolean filmed() { return film != null; }

    /** Ereignis abspielen; danach gleiten alle Teile in ihre Ruhe-Bewegung zurück. */
    public void play(String event) {
        if (film == null || intro || !film.sections.containsKey(event)) return;
        section = event;
        sectionAt = tick;
        for (int i = 0; i < film_.size(); i++) if (film.sections.get(event).tracks()[i] != null) film_.get(i).wait = 0;
    }

    /** Lichtblitze eines Ereignisses: Sekunde, Stärke, Rot, Grün, Blau (0..1). */
    public double[][] flashes(String event) {
        if (film == null) return new double[0][];
        for (var e : film.head.getAsJsonObject("fahrt").getAsJsonArray("events"))
            if (e.getAsJsonObject().get("id").getAsString().equals(event)) return SceneData.table(e.getAsJsonObject().getAsJsonArray("flash"));
        return new double[0][];
    }

    private boolean other;
    private String swapName = "";
    private Set<String> swapKeep = Set.of();

    /** Andere Welt während eines Ereignisses (Kopf „wechsel“: [ab, bis, Himmel, Teile die bleiben]): Himmel tauschen, Teile ohne eigene Spur ausblenden. */
    private boolean swapped(String event, int now) {
        if (!film.head.has("wechsel") || !film.head.getAsJsonObject("wechsel").has(event)) return false;
        var w = film.head.getAsJsonObject("wechsel").getAsJsonArray(event);
        if (now < w.get(0).getAsDouble() * 20 || now >= w.get(1).getAsDouble() * 20) return false;
        if (swapKeep.isEmpty()) { swapName = w.get(2).getAsString(); Set<String> s = new HashSet<>(); w.get(3).getAsJsonArray().forEach(e -> s.add(e.getAsString())); swapKeep = s; }
        return true;
    }

    /** Das n-te Teil mit diesem Modell für einige Ticks ausblenden (z. B. eingesammelte Kiste). */
    public void hide(String model, int n, int ticks) {
        if (film == null) return;
        for (int i = 0; i < film_.size(); i++) if (film.parts[i][0].name().equals(film.key + "_" + model) && n-- == 0) film_.get(i).gone = tick + ticks;
    }

    /** Ereignis vorzeitig beenden. */
    public void calm() { if (!intro) section = "ruhe"; }

    /** Wo ein Teil im Abschnitt zur Sekunde k ist: Ort und Blickrichtung (−z des Modells); null = gerade nicht zu sehen. */
    public org.bukkit.util.Vector[] spot(String model, String part, double k) { return spot(model, part, k, 0); }

    /** Wie oben für das n-te Teil dieses Modells; dritter Vektor = Richtung nach oben. */
    public org.bukkit.util.Vector[] spot(String model, String part, double k, int n) {
        if (film == null || !film.sections.containsKey(part)) return null;
        for (int i = 0; i < film.parts.length; i++) {
            if (!film.parts[i][0].name().startsWith(film.key + "_" + model) || n-- > 0) continue;
            Film.Track t = film.sections.get(part).tracks()[i];
            Film.Run r = t == null ? null : t.at((int) Math.floor(k * 20));
            if (r == null) return null;
            Vector3f p = new Vector3f(), s = new Vector3f();
            Quaternionf q = new Quaternionf();
            r.at(k * 20, p, q, s);
            Vector3f f = new Vector3f(0, 0, -1).rotate(q), u = new Vector3f(0, 1, 0).rotate(q);
            return new org.bukkit.util.Vector[]{new org.bukkit.util.Vector(p.x, p.y, p.z), new org.bukkit.util.Vector(f.x, f.y, f.z), new org.bukkit.util.Vector(u.x, u.y, u.z)};
        }
        return null;
    }

    /** Stelle in der Ruhe-Schleife in Ticks (für Teile, auf denen man stehen kann). */
    public int calmTick() { return Math.floorMod(tick - calmAt, film.sections.get("ruhe").ticks()); }

    private void filmTick() {
        int now = intro ? Math.max(0, tick - introAt) : tick - sectionAt;
        Film.Section calm = film.sections.get("ruhe"), cur = film.sections.get(section);
        if (!intro && cur != calm && now >= cur.ticks()) { cur = calm; section = "ruhe"; }
        int rest = Math.floorMod(tick - calmAt, calm.ticks());
        boolean swap = !intro && cur != calm && swapped(section, now);
        if (swap != other) { other = swap; String p = film.key + "_himmel_"; for (Sky k : skies) ((ItemDisplay) k.d).setItemStack(item(swap ? p + swapName + k.tex.substring(p.length()) : k.tex)); }
        for (int i = 0; i < film_.size(); i++) {
            Film.Track t = cur.tracks()[i];
            if (film_.get(i).gone > tick || swap && t == null && !swapKeep.contains(film.parts[i][0].name())) { shot(film_.get(i), null, 0, i); continue; }
            int c = cur == calm ? rest : now;
            if (t == null && !intro) { t = calm.tracks()[i]; c = rest; }
            if (film.onTop[i] && !intro && cur != calm && t != calm.tracks()[i]) { onTop(film_.get(i), t, now, calm.tracks()[i], rest, i); continue; }
            shot(film_.get(i), t, c, i);
        }
        int l = film.skyLight(section, cur == calm ? rest : now);
        String sn = film.skyName(section, cur == calm ? rest : now);
        if (!sn.equals(skyName)) { skyName = sn; for (Sky k : skies) if (!k.dusk) ((ItemDisplay) k.d).setItemStack(item(k.tex.replace("_himmel_", "_himmel_" + sn))); }
        if (!night && now > (film.evening - 3) * 20 && now % 6 == 0) for (Sky k : skies) if (k.dusk) k.d.setBrightness(new Display.Brightness((int) Math.max(10, 15 - (now / 20.0 - film.evening + 3) * 1.7), 0));
        if (l != skyLevel) { skyLevel = l; for (Sky k : skies) if (!k.dusk) k.d.setBrightness(new Display.Brightness(l, 0)); }
        if (intro) {
            double[] v = film.camera(now + 4);
            fq.set((float) v[7], (float) v[8], (float) v[9], (float) v[10]).normalize();
            boolean turn = !night && now >= film.evening * 20;
            if (turn) night = true;
            if (turn || tick % 2 == 0 && !fq.equals(skyTurn, 1e-4f)) {
                skyTurn.set(fq);
                for (Sky k : skies) {
                    k.d.setInterpolationDelay(0);
                    k.d.setInterpolationDuration(turn ? 0 : 4);
                    k.d.setTransformation(new Transformation(new Vector3f(k.pos).rotate(fq), new Quaternionf(fq).mul(k.rot), film.evening > 0 && k.dusk == night ? new Vector3f() : k.scale, new Quaternionf(HALF)));
                }
            }
        }
    }

    /** Ereignis-Bewegung (starre Bewegung der ganzen Welt) auf die weiterlaufende Ruhe-Bewegung setzen. */
    private void onTop(Shot s, Film.Track t, int c, Film.Track calm, int rest, int i) {
        Film.Run e = t.at(c), r = calm.at(rest);
        if (e == null || r == null || s.d == null || s.hidden || (tick + i) % 4 != 0) return;
        Vector3f p = new Vector3f(), k = new Vector3f();
        Quaternionf q = new Quaternionf();
        int g = Math.max(1, Math.min(8, e.to - c));
        e.at(c + g, p, q, k);
        r.at(rest + g, fp, fq, fs);
        fp.rotate(q).add(p);
        q.mul(fq, fq);
        put(s, g);
    }

    private void shot(Shot s, Film.Track t, int c, int i) {
        Film.Run r = t == null ? null : t.at(c);
        if (r == null) {
            if (!s.hidden) { s.hidden = true; for (Display d : s.d) { d.setInterpolationDelay(0); d.setInterpolationDuration(0); Transformation o = d.getTransformation(); d.setTransformation(new Transformation(o.getTranslation(), o.getLeftRotation(), new Vector3f(), o.getRightRotation())); } }
            s.run = null;
            return;
        }
        if (s.d == null) {
            // erst anlegen, wenn das Teil das erste Mal gebraucht wird
            s.d = new Display[s.m.length];
            for (int k = 0; k < s.d.length; k++) { s.d[k] = spawnItem(at(0, 0, 0), s.m[k].name()); all.add(s.d[k]); }
            fresh = true;
        }
        int l = t.light(c);
        if (l != s.light) { s.light = l; for (Display d : s.d) d.setBrightness(new Display.Brightness(l, l == 15 ? 15 : 0)); }
        boolean wrap = c < s.last && !r.loop;
        s.last = c;
        if (r != s.run || wrap) {
            // aus einem anderen Abschnitt weich herübergleiten, sonst springen
            boolean glide = !s.hidden && !wrap && s.run != null && s.track != t;
            s.track = t;
            s.run = r;
            s.hidden = false;
            if (glide) { r.at(c + 14, fp, fq, fs); put(s, 14); s.wait = 12; }
            else { r.at(c, fp, fq, fs); put(s, 0); s.wait = 0; s.kick = true; }
            return;
        }
        if (s.wait > 0) { s.wait--; return; }
        if (r.every == 0) { r.at(c, fp, fq, fs); if (!same(s)) put(s, 10); return; }
        if (!s.kick && Math.floorMod(c - r.from + i, r.every) != 0) return;
        s.kick = false;
        // doppelt so weit voraus wie der Abstand zum nächsten Ziel: ein verspätetes Paket hält die Bewegung nicht an
        int g = r.loop ? r.every * 2 : Math.max(1, Math.min(r.every * 2, r.to - c));
        r.at(c + g, fp, fq, fs);
        if (!same(s)) put(s, g);
    }

    private boolean fresh;

    private boolean same(Shot s) { if (intro) return s.pos.equals(new Vector3f(fp).mul(film.mass), 1e-3f) && s.scale.equals(new Vector3f(fs).mul(film.mass), 5e-4f) && Math.abs(s.rot.dot(fq)) > .9999995f; return s.pos.equals(fp, 2e-3f) && s.scale.equals(fs, 1e-3f) && Math.abs(s.rot.dot(fq)) > .9999995f; }

    private void put(Shot s, int dur) {
        if (intro) { fp.mul(film.mass); fs.mul(film.mass); }
        // gleiche Drehrichtung wie beim letzten Ziel, sonst dreht der Client den langen Weg
        if (s.rot.dot(fq) < 0) fq.set(-fq.x, -fq.y, -fq.z, -fq.w);
        s.pos.set(fp); s.rot.set(fq); s.scale.set(fs);
        if (!intro && (s.stage == 2 || s.stage == 0 && flipped)) { fp.set(-fp.x, (float) (film.stageUp + film.stageGap - fp.y), fp.z); fq.premul(OVER); }
        for (int k = 0; k < s.d.length; k++) {
            Film.Model m = s.m[k];
            s.d[k].setInterpolationDelay(0);
            s.d[k].setInterpolationDuration(dur);
            s.d[k].setTransformation(new Transformation(new Vector3f(fp), Film.left(fq, m.side()), Film.size(fs, m.scale(), m.side()), Film.right(m.side())));
        }
    }

    // ------------------------------------------------------------------ Takt

    private void start() {
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(arena.plugin(), this::tick, 1L, 1L);
    }

    private void clear() {
        for (Entity e : all) e.remove();
        all.clear();
        parts.clear();
        bats.clear();
        gulls.clear();
        riders.clear();
        lands.clear();
        film_.clear();
        skies.clear();
        other = false;
        shown.clear();
    }

    /** Kulisse für den Kampf aufstellen. */
    private void stage() {
        clear();
        stageZ = 0;
        centerZ = 0;
        rnd.setSeed(7);
        build();
        combatEvents = true;
        landSync = tick + 10;
        idle = 0;
        start();
        reveal();
    }

    private void tick() {
        tick++;
        try {
            dustT += dustSpeed(it(0)) / 20;
            if (intro) introTick();
            if (task == null) return;
            if (key.equals("titan") && !intro) {
                boolean look = tick < lookUntil;
                double y = look ? Math.atan2(lookX, lookZ + 65) * .8 : Math.sin(tick / 20.0 * .22) * .1, pi = look ? .42 : .3;
                headYaw += (y - headYaw) * .12;
                headPitch += (pi - headPitch) * .12;
            }
            if (film != null) filmTick();
            for (Part p : List.copyOf(parts)) p.tick();
            if (!lands.isEmpty()) moveLand();
            flyBats();
            flyGulls();
            if (key.equals("zug")) snow();
            if (tick % 10 == 0 || fresh) { fresh = false; reveal(); }
            if (!intro) music();
        } catch (Throwable t) {
            arena.plugin().getLogger().log(java.util.logging.Level.WARNING, "Fehler in der Kulisse von " + id, t);
            if (intro) endIntro(true);
        }
    }

    private void snow() {
        for (UUID u : shown.keySet()) {
            Player p = Bukkit.getPlayer(u);
            if (p == null) continue;
            Location l = p.getLocation();
            for (int i = 0; i < 4; i++)
                p.spawnParticle(Particle.SNOWFLAKE, l.getX() + (rnd.nextDouble() - .5) * 40, l.getY() + rnd.nextDouble() * 14 - 3, l.getZ() - 6 - rnd.nextDouble() * 26, 0, 0, -.08, 1.9, 1);
        }
    }

    private boolean inside(Player p) {
        Location l = p.getLocation();
        return l.getWorld().equals(arena.world()) && Math.abs(l.getX() - ox) < 180 && Math.abs(l.getZ() - oz - stageZ) < 220;
    }

    /** Teile allen Spielern mit Resource Pack zeigen, die gerade hier sind. */
    private void reveal() {
        boolean any = false;
        // wer die Verbindung verloren hat, bekommt beim Wiederkommen alles neu gezeigt
        shown.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
        for (Player p : arena.world().getPlayers()) {
            if (!inside(p)) { if (shown.remove(p.getUniqueId()) != null) quiet(p); continue; }
            any = true;
            if (!ArenaEvent.packActive.test(p)) continue;
            Set<UUID> s = shown.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
            for (Entity e : all) if (s.add(e.getUniqueId())) p.showEntity(arena.plugin(), e);
        }
        // niemand mehr da: nach 30 s abbauen
        idle = any || intro ? 0 : idle + 10;
        if (idle > 600) { clear(); stop(); }
    }

    private String sound(String what) { return "mutationsarena:spezial." + id.replace('-', '_') + "." + what; }

    /** Hintergrundklang: 24-s-Schleife, die Ränder überblenden sich. */
    private void music() {
        for (UUID u : shown.keySet()) {
            Player p = Bukkit.getPlayer(u);
            if (p == null || !arena.contains(p.getLocation()) || music.getOrDefault(u, 0) > tick) continue;
            p.playSound(p, sound("loop"), SoundCategory.MASTER, .55f, 1f);
            music.put(u, tick + 480);
        }
    }

    private void quiet(Player p) {
        if (music.remove(p.getUniqueId()) != null) p.stopSound(sound("loop"));
        p.stopSound(sound("intro"));
    }

    private void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    public void dispose() {
        endIntro(false);
        for (UUID u : new ArrayList<>(shown.keySet())) { Player p = Bukkit.getPlayer(u); if (p != null) quiet(p); }
        music.clear();
        clear();
        stop();
        lightsOn();
    }

    // ------------------------------------------------------------------ Intro

    public boolean introRunning() { return intro; }

    /** Spieler, die gerade ein Intro sehen (dürfen die Kamera nicht verlassen). */
    private static final Set<UUID> WATCHING = new HashSet<>();
    public static boolean watching(Player p) { return WATCHING.contains(p.getUniqueId()); }

    public int playIntro(Collection<Player> players, Runnable done) {
        clear();
        this.done = done;
        intro = true;
        introAt = tick + PRE;
        held = 0;
        stageZ = film != null || key.equals("wal") ? de.marc.arena.arena.ArenaManager.STAGE_Z : 0;
        centerZ = key.equals("zug") ? -90 : 0;
        rnd.setSeed(7);
        dustT = 0;
        watchers.clear();
        title = new TitleFx(data);
        Location c = camera(0);
        yaw = c.getYaw();
        camera = arena.world().spawn(c, ItemDisplay.class, d -> { base(d); d.setTeleportDuration(CAM); });
        precise(camera);
        all.add(camera);
        for (Player p : players) join(p);
        lightsOut();
        build();
        for (TextDisplay d : title.spawn(flat(c))) { riders.add(d); all.add(d); }
        TextDisplay veil = title.veil(flat(c), key.equals("titan") ? 0xA9C2B4 : 0, 1);
        riders.add(veil);
        all.add(veil);
        for (Entity e : riders) camera.addPassenger(e);
        start();
        reveal();
        showCamera();
        return PRE + (int) Math.round(data.dur * 20);
    }

    /** Winkel ungerundet senden; normale Bewegungspakete kennen nur 1,4°-Stufen, langsame Schwenks würden ruckeln. */
    private static void precise(Entity e) {
        try {
            Object h = e.getClass().getMethod("getHandle").invoke(e);
            h.getClass().getMethod("setRequiresPrecisePosition", boolean.class).invoke(h, true);
        } catch (ReflectiveOperationException x) { /* andere Serverversion: läuft weiter, nur weniger fein */ }
    }

    /** Hat der Client die Umgebung der Kamera und der Arena schon bekommen? */
    private boolean loaded(Player p) {
        int r = Math.min(5, Math.min(p.getClientViewDistance(), arena.world().getSendViewDistance()) - 1);
        int cx = camera.getLocation().getBlockX() >> 4, cz = camera.getLocation().getBlockZ() >> 4;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++)
            if (x * x + z * z <= r * r && !p.isChunkSent(Chunk.getChunkKey(cx + x, cz + z))) return false;
        return true;
    }

    private static Location flat(Location l) { Location f = l.clone(); f.setYaw(0); f.setPitch(0); return f; }

    /** Setzt einen Spieler in die Kamera. */
    public void join(Player p) {
        if (!intro) return;
        watchers.add(p.getUniqueId());
        WATCHING.add(p.getUniqueId());
        p.closeInventory();
        p.setGameMode(GameMode.SPECTATOR);
        p.teleport(camera.getLocation());
        arena.applyAmbience(p);
        p.showEntity(arena.plugin(), camera);
        shown.remove(p.getUniqueId());
        for (Entity e : all) if (e instanceof TextDisplay) p.showEntity(arena.plugin(), e);
        // alle Zuschauer sitzen in derselben Kamera: niemand soll den Kopf des anderen sehen
        for (Player o : watching()) if (o != p) { o.hidePlayer(arena.plugin(), p); p.hidePlayer(arena.plugin(), o); }
    }

    private void showCamera() {
        for (Player p : watching()) {
            p.showEntity(arena.plugin(), camera);
            for (Entity e : all) if (e instanceof TextDisplay) p.showEntity(arena.plugin(), e);
        }
    }

    private List<Player> watching() {
        List<Player> out = new ArrayList<>();
        for (UUID u : watchers) { Player p = Bukkit.getPlayer(u); if (p != null && p.isOnline()) out.add(p); }
        return out;
    }

    private Location camera(double it) {
        if (film != null) {
            double[] v = film.camera(it * 20);
            double k = v[6];
            return look(v[0] + Math.sin(it * 17) * k * .3, v[1] + Math.sin(it * 23) * k * .4, v[2], v[3], v[4], v[5]);
        }
        double[] v = data.path(Math.max(0, it));
        double sh = 0;
        for (double[] f : data.flash) if (it > f[0]) sh = Math.max(sh, Math.exp(-(it - f[0]) * 2.2));
        if (data.mode.equals("slam") && it > 1.4 && it < 4.8) sh = Math.max(sh, .22);
        if (data.mode.equals("rush")) sh = Math.max(sh, .5 * Math.exp(-Math.pow((it - 2.7) / .5, 2)));
        double y = v[1] + Math.sin(it * 23) * sh * .4 + sink(it), x = v[0] + Math.sin(it * 17) * sh * .3;
        return look(x, y, v[2], v[3] + x - v[0], v[4] + y - v[1], v[5]);
    }

    private Location look(double x, double y, double z, double tx, double ty, double tz) {
        Location l = at(x, y, z);
        double dx = tx - x, dy = ty - y, dz = tz - z;
        l.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        l.setPitch((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        return l;
    }

    private void introTick() {
        // schwarz bleiben, bis alle geladen haben (höchstens 5 s länger), sonst ruckelt der Anfang
        if (tick - introAt == -READY && held < 100 && !watching().stream().allMatch(this::loaded)) { held++; introAt++; }
        int n = tick - introAt;
        double it = n / 20.0;
        if (n == -7) landSync = tick;
        if (watching().isEmpty()) { endIntro(true); return; }
        if (n >= -PRE + 4) for (Player p : watching()) {
            if (p.getGameMode() != GameMode.SPECTATOR) p.setGameMode(GameMode.SPECTATOR);
            if (!camera.equals(p.getSpectatorTarget()) && tick % 4 == 0) p.setSpectatorTarget(camera);
        }
        // kannte ein Client die Kamera beim ersten Mal noch nicht, sitzt er spätestens jetzt darin
        if (n == -8) for (Player p : watching()) if (camera.equals(p.getSpectatorTarget())) { p.setSpectatorTarget(null); p.setSpectatorTarget(camera); }
        if (n < 0) return;
        if (n == 0) for (Player p : watching()) if (ArenaEvent.packActive.test(p)) p.playSound(p, sound("intro"), SoundCategory.MASTER, 1f, 1f);
        if (n == 1) title.veil(key.equals("titan") ? 0xA9C2B4 : 0, 0, key.equals("titan") ? 70 : 18);
        for (double[] f : data.flash) {
            int rgb = (int) (f[2] * 255) << 16 | (int) (f[3] * 255) << 8 | (int) (f[4] * 255);
            if (n == (int) Math.round(f[0] * 20)) for (Player p : watching()) ArenaEvent.host.flash(p, rgb, f[1]);
        }
        // so weit voraus, wie der Client beim Gleiten hinterherhängt
        Location c = camera(it + (CAM - 1) / 20.0);
        float dy = c.getYaw() - yaw;
        yaw += dy - 360 * Math.round(dy / 360);
        c.setYaw(yaw);
        camera.teleport(c, TeleportFlag.EntityState.RETAIN_PASSENGERS);
        // Mitfahrer werden sonst mitgedreht: der Himmel würde an der Kamera kleben und in groben Stufen zittern
        for (Entity e : riders) if (e.getYaw() != 0 || e.getPitch() != 0) e.setRotation(0, 0);
        if (tick % 10 == 0) for (Entity e : riders) if (e.isValid() && e.getVehicle() == null) camera.addPassenger(e);
        introLights(it);
        if (key.equals("wal") && it > 2.2 && it < 4.4 && tick % 2 == 0)
            for (Player p : watching()) p.spawnParticle(Particle.CLOUD, at(0, -58, -10), 40, 22, 5, 34, .12, null, true);
        if (film != null && n > 20 && n % 2 == 0 && n < film.dim.length) {
            double d = 1 - film.dim[Math.min(film.dim.length - 1, n + 2)];
            if (Math.abs(d - dim) > .02 || d == 0 && dim != 0) title.veil(0, dim = d, 3);
        }
        int ta = (int) Math.round(data.titleAt * 20);
        if (n >= ta) title.tick(n - ta);
        int end = (int) Math.round(data.dur * 20);
        // Schwarz bleibt stehen, bis der Client am neuen Ort alles geladen hat
        if (n == end - 10) for (Player p : watching()) ArenaEvent.host.black(p, 9, 21, 10);
        if (n >= end) endIntro(true);
    }

    /** @param finish done aufrufen (normales Ende oder übersprungen) */
    public void endIntro(boolean finish) {
        if (!intro) return;
        boolean early = tick - introAt < data.dur * 20 - 1;
        intro = false;
        Runnable r = done;
        done = null;
        List<Player> w = watching();
        for (UUID u : watchers) WATCHING.remove(u);
        watchers.clear();
        for (Player p : w) {
            if (early) p.stopSound(sound("intro"));
            for (Player o : w) if (o != p) p.showPlayer(arena.plugin(), o);
            if (p.getGameMode() == GameMode.SPECTATOR) p.setSpectatorTarget(null);
        }
        title = null;
        clear();
        lightsOn();
        if (!finish) { stop(); return; }
        stage();
        for (Player p : w) music.put(p.getUniqueId(), tick + (early ? 10 : 30));
        if (r != null) r.run();
        // bis die vielen Teile der Kulisse beim Client angekommen sind, bleibt das Bild schwarz
        if (film != null) for (Player p : w) ArenaEvent.host.black(p, 0, 22, 6);
        if (film != null) Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> { for (Player p : w) if (p.isOnline()) ArenaEvent.host.black(p, 0, 20, 6); }, 2L);
    }

    // ------------------------------------------------------------------ Lichter

    private void lightsOut() {
        if (!key.equals("kath") && !key.equals("loch")) return;
        lights = new ArrayList<>(arena.built().marker("licht"));
        // Kathedrale: Reihe für Reihe nach hinten; Ereignishorizont: von der Mitte nach außen
        if (key.equals("kath")) lights.sort(Comparator.comparingInt(m -> -m[2]));
        else lights.sort(Comparator.comparingInt(m -> m[0] * m[0] + m[2] * m[2]));
        for (int[] m : lights) {
            Block b = arena.relBlock(m[0], m[1], m[2]);
            BlockData d = b.getBlockData();
            lightsOff.put(b, d.clone());
            if (d instanceof Lightable li) { li.setLit(false); b.setBlockData(li, false); }
            else b.setBlockData(Material.AIR.createBlockData(), false);
        }
    }

    private void introLights(double it) {
        // in Gruppen: jede Änderung lässt den Client Chunks neu bauen
        if (lightsOff.isEmpty() || tick % 8 != 0) return;
        while (!lights.isEmpty()) {
            int[] m = lights.get(0);
            boolean on = key.equals("kath") ? it >= 3.4 || -m[2] < mix(-50, 32, clamp(it / 3)) : it >= 2.4 + Math.hypot(m[0], m[2]) / 30 * 2;
            if (!on) return;
            lights.remove(0);
            Block b = arena.relBlock(m[0], m[1], m[2]);
            BlockData d = lightsOff.remove(b);
            if (d != null) b.setBlockData(d, false);
        }
    }

    private void lightsOn() {
        for (Map.Entry<Block, BlockData> e : lightsOff.entrySet()) e.getKey().setBlockData(e.getValue(), false);
        lightsOff.clear();
        lights = List.of();
    }

    // ------------------------------------------------------------------ Bröckelnder Rand (Ereignishorizont)

    private List<int[]> edge;
    private int edgeAt;

    /** Säulen außerhalb des Radius r brechen weg und fliegen Richtung Loch. */
    public void crumble(double r, int age) {
        if (edge == null || age < 20) {
            edge = new ArrayList<>();
            for (long k : arena.built().keys) edge.add(new int[]{Canvas.kx(k), Canvas.ky(k), Canvas.kz(k)});
            edge.sort(Comparator.comparingDouble(c -> -rim(c)));
            edgeAt = 0;
        }
        if (age < 700) return;
        int flying = 0;
        while (edgeAt < edge.size() && rim(edge.get(edgeAt)) > r + 1.2) {
            int[] c = edge.get(edgeAt++);
            Block b = arena.relBlock(c[0], c[1], c[2]);
            if (b.getType().isAir()) continue;
            BlockData d = b.getBlockData();
            arena.setTemp(b, Material.AIR.createBlockData());
            if (flying < 3 && b.getType().isOccluding() && arena.random.nextInt(9) == 0) { flying++; fling(b, d); }
        }
    }

    private static double rim(int[] c) {
        double h = Math.sin(c[0] * 12.9898 + c[2] * 78.233) * 43758.5453;
        return Math.hypot(c[0], c[2]) + (h - Math.floor(h)) * 2;
    }

    private void fling(Block b, BlockData d) {
        Location l = b.getLocation();
        BlockDisplay e = arena.world().spawn(l, BlockDisplay.class, x -> { x.setBlock(d); x.setPersistent(false); x.setViewRange(4); x.addScoreboardTag(TAG); });
        arena.trackEntity(e);
        if (arena.random.nextInt(3) == 0) for (Player p : arena.viewers()) p.playSound(l, org.bukkit.Sound.BLOCK_DEEPSLATE_BREAK, .7f, .6f);
        float sx = arena.random.nextFloat() * 6 - 3;
        Bukkit.getScheduler().runTaskLater(arena.plugin(), () -> {
            e.setInterpolationDelay(0);
            e.setInterpolationDuration(50);
            e.setTransformation(new Transformation(new Vector3f(sx, 14, -46), new Quaternionf().rotateXYZ(2.6f, sx / 2, 1.4f), new Vector3f(.1f), new Quaternionf()));
        }, 2L);
        Bukkit.getScheduler().runTaskLater(arena.plugin(), e::remove, 53L);
    }
}
