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
import org.bukkit.World;
import org.bukkit.WeatherType;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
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

    // Drache und Vulkane (nur mit Resource Pack sichtbar)
    private CitadelDragon dragon;
    private final List<CitadelVolcano> volcanoes = new ArrayList<>();
    private final List<Entity> packOnly = new ArrayList<>();
    private final java.util.Set<java.util.UUID> viewers = new java.util.HashSet<>();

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
        packOnly.clear();
        viewers.clear();
        volcanoes.clear();
        dragon = new CitadelDragon(heart, TAG, packOnly);
        int vi = 0;
        for (int[] m : built.marker("volcano")) {
            Vector3f top = at(m).toVector().subtract(heart.toVector()).toVector3f();
            volcanoes.add(new CitadelVolcano(dragon, heart, top, DragonCitadel.VOLCANOES[vi][5], vi, TAG));
            vi++;
        }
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
        if (t % 20 == 1) syncViewers();
        dragon.tick();
        for (CitadelVolcano v : volcanoes) v.tick();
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

    /** Displays mit eigenen Modellen nur Spielern mit geladenem Resource Pack zeigen. */
    private void syncViewers() {
        java.util.Set<java.util.UUID> now = new java.util.HashSet<>();
        for (Player p : heart.getWorld().getPlayers()) {
            if (!Screen.pack(p)) continue;
            now.add(p.getUniqueId());
            if (viewers.add(p.getUniqueId())) for (Entity e : packOnly) if (e.isValid()) p.showEntity(manager.plugin(), e);
        }
        viewers.retainAll(now);
    }
}
