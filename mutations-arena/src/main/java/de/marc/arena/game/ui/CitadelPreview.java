package de.marc.arena.game.ui;

import de.marc.arena.arena.build.BuiltArena;
import de.marc.arena.arena.build.designs.DragonCitadel;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.WeatherType;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Vorschau der Drachenzitadelle (noch nicht im Spiel): Bau abseits der Lobby, dazu ein großer Drache aus
 * Display-Blöcken, der um die Burg kreist und Feuer speit, Runenringe ums Drachenherz, Gewitterblitze,
 * Asche, Funken und Glut.
 */
public final class CitadelPreview {

    public static final int OX = de.marc.arena.arena.ArenaManager.L2X, OY = 230, OZ = de.marc.arena.arena.ArenaManager.L2Z;
    private static CitadelPreview instance;
    public static CitadelPreview get() { return instance; }
    private static final String TAG = "mutationsarena_citadel";

    private final GameManager manager;
    private BuiltArena built;
    private BukkitTask task;
    private long t;
    private final Random rnd = new Random(11);

    // Drache
    private static final int SEGMENTS = 16, LAG = 3;
    private final List<BlockDisplay> body = new ArrayList<>();
    private final List<BlockDisplay> spikes = new ArrayList<>();
    private final float[] segSize = new float[SEGMENTS];
    private final List<BlockDisplay> wings = new ArrayList<>();   // links innen, links außen, rechts innen, rechts außen (+ Kanten)
    private ItemDisplay head;
    private final Deque<Location> path = new ArrayDeque<>();
    private int breath;

    // Drachenherz
    private final List<BlockDisplay> runesA = new ArrayList<>(), runesB = new ArrayList<>();
    private Location heart;

    public CitadelPreview(GameManager manager) { this.manager = manager; instance = this; }

    /** Belebt die Drachenzitadelle als zweite Lobby (Drache, Runenringe, Funken, Blitze). */
    public void start() {
        built = ((de.marc.arena.arena.ArenaManager) manager.arenas()).citadel();
        if (built == null) return;
        spawnEffects();
    }

    private Location at(int[] m) { return new Location(manager.world(), OX + m[0] + 0.5, OY + m[1], OZ + m[2] + 0.5); }

    public void open(Player p) {
        if (built != null) { tp(p); return; }
        if (((de.marc.arena.arena.ArenaManager) manager.arenas()).citadel() != null) { start(); if (built != null) { tp(p); return; } }
        p.sendMessage(Text.msg("<gold>Drachenzitadelle wird aufgebaut … das dauert einen Moment."));
        ((de.marc.arena.arena.ArenaManager) manager.arenas()).placePreview(new DragonCitadel(), OX, OY, OZ, b -> {
            built = b;
            spawnEffects();
            p.sendMessage(Text.msg("<gold>Drachenzitadelle fertig (" + b.size() + " Blöcke)."));
            tp(p);
        });
    }

    private void tp(Player p) {
        List<int[]> s = built.marker("spawn");
        Location l = at(s.isEmpty() ? new int[]{0, 0, 20} : s.get(0));
        l.setYaw(180);
        p.teleport(l);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        World w = manager.world();
        if (w != null) for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }

    private BlockDisplay block(Location l, Material m, Transformation tr, Color glow, int light) {
        return l.getWorld().spawn(l, BlockDisplay.class, d -> {
            d.setBlock(m.createBlockData());
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setViewRange(6f);
            d.setBrightness(new Display.Brightness(light, light));
            d.setTransformation(tr);
            if (glow != null) { d.setGlowing(true); d.setGlowColorOverride(glow); }
        });
    }

    private static Transformation cube(float s) {
        return new Transformation(new Vector3f(-s / 2, -s / 2, -s / 2), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf());
    }

    private void text(String marker, String mini, float scale) {
        for (int[] m : built.marker(marker)) {
            Location l = at(m);
            l.getWorld().spawn(l, TextDisplay.class, d -> {
                d.text(Text.mm(mini));
                d.setPersistent(false);
                d.addScoreboardTag(TAG);
                d.setBillboard(Display.Billboard.VERTICAL);
                d.setShadowed(true);
                d.setDefaultBackground(false);
                d.setBackgroundColor(Color.fromARGB(120, 20, 4, 2));
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(6f);
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
            });
        }
    }

    // ------------------------------------------------------------------ Aufbau

    private void spawnEffects() {
        stop();
        heart = at(built.marker("heart").get(0));
        Location start = heart.clone().add(48, 40, 0);
        // Drachenkörper: Hals (dünner) – Rumpf (dick) – Schwanz (spitz zulaufend)
        for (int i = 0; i < SEGMENTS; i++) {
            float s = i < 4 ? 1.6f + i * 0.35f : i < 8 ? 3.2f : (float) Math.max(0.5, 3.0 - (i - 8) * 0.34);
            segSize[i] = s;
            body.add(block(start, i % 3 == 1 ? Material.GRAY_CONCRETE : Material.BLACK_CONCRETE, cube(s), Color.fromRGB(0x5A1A7A), 12));
            float sp = s * 0.35f;
            spikes.add(block(start, Material.GRAY_CONCRETE,
                    new Transformation(new Vector3f(-sp / 4, s / 2 - 0.05f, -sp / 2), new Quaternionf(), new Vector3f(sp / 2, sp, sp), new Quaternionf()), null, 9));
        }
        for (int k = 0; k < 8; k++)
            wings.add(block(start, k % 4 >= 2 ? Material.BLACK_CONCRETE : Material.GRAY_CONCRETE, cube(1), Color.fromRGB(0x5A1A7A), 12));
        head = start.getWorld().spawn(start, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.DRAGON_HEAD));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setViewRange(6f);
            d.setBrightness(new Display.Brightness(10, 10));
            d.setTransformation(new Transformation(new Vector3f(0, 0.3f, 0.6f), new Quaternionf().rotateY((float) Math.PI), new Vector3f(3.4f, 3.4f, 3.4f), new Quaternionf()));
        });
        // Runenringe ums Drachenherz
        for (int k = 0; k < 36; k++) {
            runesA.add(block(heart, k % 3 == 0 ? Material.ORANGE_STAINED_GLASS : Material.RED_STAINED_GLASS, cube(0.45f), Color.fromRGB(0xFF6A00), 15));
            runesB.add(block(heart, Material.YELLOW_STAINED_GLASS, cube(0.3f), Color.fromRGB(0xFFD000), 15));
        }
        // Feuersäule über dem Ei
        block(heart.clone().add(0, 7, 0), Material.ORANGE_STAINED_GLASS,
                new Transformation(new Vector3f(-0.3f, 0, -0.3f), new Quaternionf(), new Vector3f(0.6f, 90f, 0.6f), new Quaternionf()), null, 15);
        // Schilder
        String fire = "<gradient:#FFE14D:#FF6A00:#C21807><bold>";
        text("sign_gate", fire + "D R A C H E N Z I T A D E L L E</bold></gradient>", 3.2f);
        text("sign_keep", fire + "♛ Thronsaal</bold></gradient>\n<#FFB080>Siegerehrung", 3.0f);
        task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 1L, 1L);
    }

    // ------------------------------------------------------------------ Animation

    private void tick() {
        t++;
        World w = heart.getWorld();
        dragon();
        // Runenringe
        if (t % 3 == 0) {
            Quaternionf qa = new Quaternionf().rotateX(0.35f).rotateY(t * 0.02f), qb = new Quaternionf().rotateZ(-0.5f).rotateY(-t * 0.03f);
            ring(runesA, qa, 7.5f, 0.45f, 0);
            ring(runesB, qb, 9.5f, 0.3f, 0);
        }
        if (t % 2 == 0) {
            w.spawnParticle(Particle.FLAME, heart, 3, 3.5, 5, 3.5, 0.01);
            w.spawnParticle(Particle.DRIPPING_LAVA, heart.clone().add(0, -6, 0), 1, 1.5, 0.1, 1.5, 0);
        }
        // Feuerschalen und Lava-Fälle
        if (t % 4 == 0) {
            for (int[] m : built.marker("brazier")) w.spawnParticle(Particle.FLAME, at(m), 2, 0.2, 0.2, 0.2, 0.02);
            for (int[] m : built.marker("lavafall")) {
                w.spawnParticle(Particle.LAVA, at(m), 3, 1.5, 0.5, 1.5, 0);
                w.spawnParticle(Particle.LARGE_SMOKE, at(m), 2, 1.5, 0.5, 1.5, 0.02);
            }
        }
        // Gewitter: Blitze in der Ferne (nur Effekt)
        if (t % 90 == 0 || (t % 30 == 0 && rnd.nextDouble() < 0.2)) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 70 + rnd.nextDouble() * 70;
            w.strikeLightningEffect(heart.clone().add(Math.cos(a) * r, -30 + rnd.nextDouble() * 50, Math.sin(a) * r));
        }
        // Zuschauer: Nacht, Regen, Asche und Funken
        for (Player p : w.getPlayers()) {
            Location pl = p.getLocation();
            if (Math.abs(pl.getZ() - OZ) > 220 || Math.abs(pl.getX() - OX) > 220) continue;
            p.spawnParticle(Particle.ASH, pl.clone().add(0, 6, 0), 30, 14, 6, 14, 0);
            p.spawnParticle(Particle.SMALL_FLAME, pl.clone().add(0, 1, 0), 2, 10, 4, 10, 0.03);
        }
    }

    private void ring(List<BlockDisplay> ds, Quaternionf q, float r, float s, float y) {
        for (int i = 0; i < ds.size(); i++) {
            double a = i * Math.PI * 2 / ds.size();
            Vector3f v = q.transform(new Vector3f((float) Math.cos(a) * r, y, (float) Math.sin(a) * r));
            BlockDisplay d = ds.get(i);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(3);
            d.setTransformation(new Transformation(new Vector3f(v.x - s / 2, v.y - s / 2, v.z - s / 2), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf()));
        }
    }

    /** Kopf fliegt eine Schleifenbahn um die Burg, der Körper folgt der Spur des Kopfes. */
    private void dragon() {
        double ph = t * 0.0045;
        double r = 46 + Math.sin(ph * 3) * 10;
        double x = Math.cos(ph) * r, z = Math.sin(ph) * r, y = 34 + Math.sin(ph * 2.3) * 10;
        Location h = heart.clone().add(x, y, z);
        path.addFirst(h);
        while (path.size() > SEGMENTS * LAG + 2) path.removeLast();
        List<Location> pts = new ArrayList<>(path);
        // Kopf
        Location hn = pts.get(0), hp = pts.get(Math.min(2, pts.size() - 1));
        Vector dir = hn.toVector().subtract(hp.toVector());
        if (dir.lengthSquared() < 1e-6) dir = new Vector(1, 0, 0);
        Location hl = hn.clone();
        hl.setDirection(dir);
        head.setTeleportDuration(2);
        head.teleport(hl.clone().add(dir.clone().normalize().multiply(1.2)));
        for (int i = 0; i < SEGMENTS; i++) {
            int idx = Math.min(pts.size() - 1, (i + 1) * LAG);
            int nx = Math.max(0, idx - LAG);
            Location p = pts.get(idx).clone();
            // Schwanz schlängelt sich
            if (i >= 8) {
                double wig = Math.sin(t * 0.15 - i * 0.6) * 0.25 * (i - 7);
                Vector side = pts.get(nx).toVector().subtract(p.toVector()).crossProduct(new Vector(0, 1, 0));
                if (side.lengthSquared() > 1e-6) p.add(side.normalize().multiply(wig));
            }
            Vector d = pts.get(nx).toVector().subtract(p.toVector());
            if (d.lengthSquared() > 1e-6) p.setDirection(d);
            body.get(i).setTeleportDuration(2);
            body.get(i).teleport(p);
            spikes.get(i).setTeleportDuration(2);
            spikes.get(i).teleport(p);
        }
        // Flügel an Segment 5, schlagen langsam
        Location wb = body.get(5).getLocation();
        double flap = Math.sin(t * 0.09) * 0.75;
        for (int side = 0; side < 2; side++) {
            float sg = side == 0 ? 1 : -1;
            Quaternionf qIn = new Quaternionf().rotateZ((float) (sg * flap));
            Quaternionf qOut = new Quaternionf(qIn).rotateZ((float) (sg * (flap * 0.6 - 0.15)));
            Vector3f pivot = new Vector3f(sg * 1.5f, 0.6f, -2.5f);
            Vector3f tipIn = qIn.transform(new Vector3f(sg * 9f, 0, 0)).add(pivot);
            setWing(wings.get(side * 4), wb, pivot, qIn, sg, 9f, 0.25f, 6.5f);
            setWing(wings.get(side * 4 + 1), wb, tipIn, qOut, sg, 8f, 0.2f, 4.5f);
            setWing(wings.get(side * 4 + 2), wb, pivot.add(0, 0.2f, 6.4f, new Vector3f()), qIn, sg, 9f, 0.45f, 0.45f);    // Vorderkante
            setWing(wings.get(side * 4 + 3), wb, new Vector3f(tipIn).add(0, 0.15f, 4.4f), qOut, sg, 8f, 0.35f, 0.35f);
        }
        // Feueratem
        if (breath <= 0 && t % 260 == 0) {
            breath = 50;
            hn.getWorld().playSound(hn, Sound.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 3f, 0.9f);
        }
        if (breath > 0) {
            breath--;
            Vector f = dir.clone().normalize();
            for (int k = 1; k <= 8; k++) {
                Location fl = hl.clone().add(f.clone().multiply(2 + k * 1.6));
                hn.getWorld().spawnParticle(Particle.FLAME, fl, 6, 0.25 * k * 0.3, 0.25 * k * 0.3, 0.25 * k * 0.3, 0.04);
                if (k > 5) hn.getWorld().spawnParticle(Particle.LARGE_SMOKE, fl, 2, 0.6, 0.6, 0.6, 0.02);
            }
            if (breath % 10 == 0) hn.getWorld().playSound(hn, Sound.ENTITY_BLAZE_SHOOT, SoundCategory.HOSTILE, 2.5f, 0.6f);
        }
        if (t % 200 == 100) hn.getWorld().playSound(hn, Sound.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.HOSTILE, 3f, 0.8f);
    }

    /** Flügelteil: Platte von pivot aus nach außen (x), Breite nach hinten (z), gedreht um q. */
    private void setWing(BlockDisplay d, Location base, Vector3f pivot, Quaternionf q, float sg, float len, float thick, float width) {
        Vector3f min = new Vector3f(sg > 0 ? 0 : -len, -thick / 2, -width + 0.0f);
        Vector3f tr = q.transform(new Vector3f(min)).add(pivot);
        d.setTeleportDuration(2);
        d.teleport(base);
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(2);
        d.setTransformation(new Transformation(tr, new Quaternionf(q), new Vector3f(len, thick, width), new Quaternionf()));
    }
}
