package de.marc.arena.game.ui;

import de.marc.arena.arena.build.BuiltArena;
import de.marc.arena.arena.build.designs.NeonCity;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.WeatherType;
import org.bukkit.block.data.BlockData;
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
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Vorschau der Neon-Stadt (noch nicht im Spiel): baut den Plan abseits der Lobby auf und belebt ihn mit
 * Holo-Globus, Holo-Koi, Fluggleitern, Hochbahn, Luftschiff, Suchscheinwerfern, Werbe-Hologrammen und Regen.
 */
public final class NeonPreview {

    public static final int OX = 0, OY = 140, OZ = 3000;
    private static final String TAG = "mutationsarena_neon";

    private final GameManager manager;
    private BuiltArena built;
    private BukkitTask task;
    private long t;
    private final Random rnd = new Random(7);

    // bewegte Gruppen
    private final List<Display> globe = new ArrayList<>(), ringA = new ArrayList<>(), ringB = new ArrayList<>();
    private final List<float[]> globePts = new ArrayList<>(), ringAPts = new ArrayList<>(), ringBPts = new ArrayList<>();
    private Display core;
    private final List<List<Display>> koi = new ArrayList<>();
    private final List<List<Display>> cars = new ArrayList<>();
    private final List<double[]> carLanes = new ArrayList<>();   // r, y, speed, phase, wobble
    private final List<List<Display>> train = new ArrayList<>();
    private final List<Display> blimp = new ArrayList<>();
    private final List<TextDisplay> blimpScreens = new ArrayList<>();
    private final List<BlockDisplay> searchlights = new ArrayList<>();
    private final List<BlockDisplay> beacons = new ArrayList<>();
    private final List<TextDisplay> ads = new ArrayList<>();
    private final List<ItemDisplay> spinners = new ArrayList<>();

    private static final String[][] ADS = {
            {"<gradient:#FF3CAC:#784BA0><bold>KAIJU-KOLA</bold></gradient>", "<#4DFFF3>Jetzt mit 300 % mehr Blitz"},
            {"<gradient:#00F5FF:#0066FF><bold>NEURO-NUDELN</bold></gradient>", "<#FF6BD5>Denk schneller. Iss schneller."},
            {"<gradient:#FFE14D:#FF6B00><bold>MUTAGEN ™</bold></gradient>", "<#FFFFFF>Werde, wer du sein willst"},
            {"<gradient:#7CFF8A:#00B36B><bold>サイバー寿司</bold></gradient>", "<#FFE14D>Cyber-Sushi · 24/7"},
            {"<gradient:#FF6BD5:#4DFFF3><bold>CHROM-KLINIK</bold></gradient>", "<#C58BFF>Neue Arme ab 999 Gold"},
            {"<gradient:#FF2A2A:#FF9E2C><bold>ARENA-WETTEN</bold></gradient>", "<#FFFFFF>Setz auf deinen Favoriten"},
            {"<gradient:#4DFFF3:#C58BFF><bold>ネオン ・ ネオン</bold></gradient>", "<#7CFF8A>Die Stadt schläft nie"},
            {"<gradient:#FFE14D:#FF3CAC><bold>HOLO-KOI</bold></gradient>", "<#4DFFF3>Dein Haustier aus Licht"},
    };

    public NeonPreview(GameManager manager) { this.manager = manager; }

    private Location at(int[] m) { return new Location(manager.world(), OX + m[0] + 0.5, OY + m[1], OZ + m[2] + 0.5); }
    private Location at(double x, double y, double z) { return new Location(manager.world(), OX + x, OY + y, OZ + z); }

    /** Baut die Stadt (falls nötig) und bringt den Spieler hin. */
    public void open(Player p) {
        if (built != null) { tp(p); return; }
        p.sendMessage(Text.msg("<aqua>Neon-Stadt wird aufgebaut … das dauert einen Moment."));
        ((de.marc.arena.arena.ArenaManager) manager.arenas()).placePreview(new NeonCity(), OX, OY, OZ, b -> {
            built = b;
            spawnEffects();
            p.sendMessage(Text.msg("<aqua>Neon-Stadt fertig (" + b.size() + " Blöcke)."));
            tp(p);
        });
    }

    private void tp(Player p) {
        List<int[]> s = built.marker("spawn");
        Location l = at(s.isEmpty() ? new int[]{0, 0, 13} : s.get(0));
        l.setYaw(180);
        p.teleport(l);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        World w = manager.world();
        if (w != null) for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }

    // ------------------------------------------------------------------ Hilfen

    private BlockDisplay block(Location l, Material m, float sx, float sy, float sz, float tx, float ty, float tz, Color glow) {
        BlockData bd = m.createBlockData();
        return l.getWorld().spawn(l, BlockDisplay.class, d -> {
            d.setBlock(bd);
            prep(d);
            d.setTransformation(new Transformation(new Vector3f(tx, ty, tz), new Quaternionf(), new Vector3f(sx, sy, sz), new Quaternionf()));
            if (glow != null) { d.setGlowing(true); d.setGlowColorOverride(glow); }
        });
    }

    private void prep(Display d) {
        d.setPersistent(false);
        d.addScoreboardTag(TAG);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setViewRange(6f);
    }

    private TextDisplay text(Location l, String mini, float scale, int bgAlpha, Display.Billboard bb) {
        return l.getWorld().spawn(l, TextDisplay.class, d -> {
            d.text(Text.mm(mini));
            prep(d);
            d.setBillboard(bb);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(bgAlpha, 10, 4, 24));
            d.setLineWidth(400);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
        });
    }

    private static void move(Display d, Location l, int dur) {
        d.setTeleportDuration(dur);
        d.teleport(l);
    }

    // ------------------------------------------------------------------ Aufbau der Effekte

    private void spawnEffects() {
        stop();
        World w = manager.world();
        // --- Holo-Globus mit zwei Ringen und Kern
        Location c = at(built.marker("holo_core").get(0));
        float R = 6.5f;
        for (int lat = -60; lat <= 60; lat += 30)
            for (int lon = 0; lon < 360; lon += 20) {
                double la = Math.toRadians(lat), lo = Math.toRadians(lon);
                globePts.add(new float[]{(float) (Math.cos(la) * Math.cos(lo) * R), (float) (Math.sin(la) * R), (float) (Math.cos(la) * Math.sin(lo) * R)});
            }
        for (int lon = 0; lon < 360; lon += 45)
            for (int lat = -75; lat <= 75; lat += 15) {
                double la = Math.toRadians(lat), lo = Math.toRadians(lon);
                globePts.add(new float[]{(float) (Math.cos(la) * Math.cos(lo) * R), (float) (Math.sin(la) * R), (float) (Math.cos(la) * Math.sin(lo) * R)});
            }
        for (float[] p : globePts) globe.add(block(c, Material.LIGHT_BLUE_STAINED_GLASS, 0.32f, 0.32f, 0.32f, p[0], p[1], p[2], Color.fromRGB(0x4DFFF3)));
        for (int k = 0; k < 40; k++) {
            double a = k * Math.PI * 2 / 40;
            ringAPts.add(new float[]{(float) (Math.cos(a) * 10), 0, (float) (Math.sin(a) * 10)});
            ringBPts.add(new float[]{(float) (Math.cos(a) * 12.5), 0, (float) (Math.sin(a) * 12.5)});
        }
        for (float[] p : ringAPts) ringA.add(block(c, Material.MAGENTA_STAINED_GLASS, 0.45f, 0.2f, 0.45f, p[0], p[1], p[2], Color.fromRGB(0xFF3CAC)));
        for (float[] p : ringBPts) ringB.add(block(c, Material.YELLOW_STAINED_GLASS, 0.3f, 0.15f, 0.3f, p[0], p[1], p[2], Color.fromRGB(0xFFE14D)));
        core = block(c, Material.SEA_LANTERN, 2.6f, 2.6f, 2.6f, -1.3f, -1.3f, -1.3f, Color.fromRGB(0x9FFFFF));
        // Lichtsäule nach oben
        block(c.clone().add(0, -8, 0), Material.LIGHT_BLUE_STAINED_GLASS, 0.5f, 120f, 0.5f, -0.25f, 0, -0.25f, null);
        text(c.clone().add(0, 9.5, 0), "<gradient:#4DFFF3:#FF3CAC><bold>N E O N - S T A D T</bold></gradient>\n<#C58BFF>Holo-Kern · Lobby 2", 3.0f, 0, Display.Billboard.VERTICAL);

        // --- zwei Holo-Koi
        for (int k = 0; k < 2; k++) {
            List<Display> fish = new ArrayList<>();
            Color[] cols = {Color.fromRGB(0xFF7A1A), Color.fromRGB(0xFFFFFF)};
            for (int s = 0; s < 9; s++) {
                float sc = (float) (1.5 * (1 - s / 11.0));
                Material m = s % 3 == 1 ? Material.WHITE_STAINED_GLASS : Material.ORANGE_STAINED_GLASS;
                fish.add(block(c, m, sc, sc * 0.7f, sc, -sc / 2, -sc * 0.35f, -sc / 2, cols[s % 3 == 1 ? 1 : 0]));
            }
            fish.add(block(c, Material.ORANGE_STAINED_GLASS, 0.15f, 1.2f, 1.6f, -0.075f, -0.6f, -0.8f, cols[0]));   // Schwanzflosse
            koi.add(fish);
        }

        // --- Fluggleiter
        Color[] glows = {Color.fromRGB(0xFF3CAC), Color.fromRGB(0x4DFFF3), Color.fromRGB(0x7CFF8A), Color.fromRGB(0xFFE14D)};
        for (int k = 0; k < 14; k++) {
            double r = 30 + rnd.nextDouble() * 34, y = 16 + rnd.nextDouble() * 50, sp = (0.006 + rnd.nextDouble() * 0.008) * (k % 2 == 0 ? 1 : -1);
            carLanes.add(new double[]{r, y, sp, rnd.nextDouble() * Math.PI * 2, rnd.nextDouble() * 4});
            Location l = c.clone();
            Color g = glows[k % glows.length];
            List<Display> car = new ArrayList<>();
            car.add(block(l, Material.BLACK_CONCRETE, 1.1f, 0.45f, 2.4f, -0.55f, 0, -1.2f, null));
            car.add(block(l, Material.TINTED_GLASS, 0.9f, 0.4f, 1.2f, -0.45f, 0.45f, -0.5f, null));
            car.add(block(l, Material.SEA_LANTERN, 0.9f, 0.18f, 0.1f, -0.45f, 0.15f, 1.2f, Color.WHITE));
            car.add(block(l, Material.RED_CONCRETE, 0.9f, 0.18f, 0.1f, -0.45f, 0.15f, -1.3f, Color.RED));
            car.add(block(l, k % 2 == 0 ? Material.MAGENTA_STAINED_GLASS : Material.CYAN_STAINED_GLASS, 1.3f, 0.06f, 2.6f, -0.65f, -0.1f, -1.3f, g));
            cars.add(car);
        }

        // --- Hochbahn (3 Wagen)
        for (int k = 0; k < 3; k++) {
            List<Display> wagon = new ArrayList<>();
            Location l = c.clone();
            wagon.add(block(l, Material.WHITE_CONCRETE, 1.8f, 1.9f, 5.4f, -0.9f, 0, -2.7f, null));
            wagon.add(block(l, Material.LIGHT_BLUE_STAINED_GLASS, 1.86f, 0.7f, 4.6f, -0.93f, 0.9f, -2.3f, Color.fromRGB(0x4DFFF3)));
            wagon.add(block(l, Material.MAGENTA_CONCRETE, 1.84f, 0.18f, 5.42f, -0.92f, 0.4f, -2.71f, Color.fromRGB(0xFF3CAC)));
            wagon.add(block(l, Material.GRAY_CONCRETE, 1.4f, 0.3f, 5.0f, -0.7f, -0.3f, -2.5f, null));
            train.add(wagon);
        }

        // --- Luftschiff mit Bildschirmen
        Location bl = c.clone();
        blimp.add(block(bl, Material.LIGHT_GRAY_CONCRETE, 7f, 5f, 18f, -3.5f, -2.5f, -9f, null));
        blimp.add(block(bl, Material.LIGHT_GRAY_CONCRETE, 5f, 3.5f, 22f, -2.5f, -1.75f, -11f, null));
        blimp.add(block(bl, Material.GRAY_CONCRETE, 2.4f, 1.4f, 5f, -1.2f, -3.6f, -2.5f, null));
        blimp.add(block(bl, Material.GRAY_CONCRETE, 0.4f, 4f, 3f, -0.2f, 0f, -12.5f, null));
        for (int side = 0; side < 2; side++) {
            TextDisplay td = text(bl, "", 3.2f, 220, Display.Billboard.FIXED);
            blimpScreens.add(td);
        }

        // --- Werbe-Hologramme an den Fassaden
        int i = 0;
        for (String f : new String[]{"n", "e", "s", "w"}) {
            float yaw = switch (f) { case "n" -> 180f; case "e" -> -90f; case "w" -> 90f; default -> 0f; };
            for (int[] m : built.marker("ad_" + f)) {
                String[] ad = ADS[i++ % ADS.length];
                Location l = at(m);
                l.setYaw(yaw);
                TextDisplay td = text(l, ad[0] + "\n" + ad[1], 2.6f + rnd.nextFloat(), 170, Display.Billboard.FIXED);
                td.setRotation(yaw, 0);
                ads.add(td);
            }
        }
        sign("sign_mega", "<gradient:#FF3CAC:#784BA0><bold>M E G A - T U R M</bold></gradient>\n<#4DFFF3>Arenen · Ruhm · Gold", 5f, 0f);
        sign("sign_market", "<gradient:#FFE14D:#FF6B00><bold>NACHTMARKT</bold></gradient>\n<#FF6BD5>夜市 · Händler", 3.4f, Float.NaN);
        sign("sign_arcade", "<gradient:#7CFF8A:#4DFFF3><bold>PIXELPALAST</bold></gradient>\n<#FFE14D>Ruhmeshalle · Trophäen", 3.4f, -90f);
        sign("sign_gate", "<gradient:#FF3CAC:#4DFFF3><bold>METRO ⇣ ARENEN</bold></gradient>", 3.2f, 180f);
        for (int[] m : built.marker("shopsign")) {
            String[] ad = ADS[rnd.nextInt(ADS.length)];
            text(at(m), ad[0], 1.2f, 140, Display.Billboard.VERTICAL);
        }
        // kleine drehende Hologramme auf den Säulen
        Material[] items = {Material.DIAMOND, Material.ENDER_EYE, Material.NETHER_STAR, Material.HEART_OF_THE_SEA, Material.ECHO_SHARD, Material.AMETHYST_CLUSTER, Material.TOTEM_OF_UNDYING, Material.RECOVERY_COMPASS};
        int j = 0;
        for (int[] m : built.marker("holo_small")) {
            Material mat = items[j++ % items.length];
            spinners.add(w.spawn(at(m).add(0, 0.4, 0), ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(mat));
                prep(d);
                d.setGlowing(true);
                d.setGlowColorOverride(Color.fromRGB(0x4DFFF3));
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf()));
            }));
        }
        // Suchscheinwerfer (die höchsten Dächer)
        List<int[]> sl = new ArrayList<>(built.marker("searchlight"));
        sl.sort(Comparator.comparingInt((int[] m) -> -m[1]));
        for (int k = 0; k < Math.min(8, sl.size()); k++) {
            BlockDisplay beam = block(at(sl.get(k)), Material.LIGHT_BLUE_STAINED_GLASS, 0.22f, 0.22f, 48f, -0.11f, -0.11f, 0f, null);
            beam.setBrightness(new Display.Brightness(15, 15));
            searchlights.add(beam);
        }
        // rote Flugwarnlichter
        List<int[]> bc = new ArrayList<>(built.marker("beacon"));
        bc.sort(Comparator.comparingInt((int[] m) -> -m[1]));
        for (int k = 0; k < Math.min(30, bc.size()); k++)
            beacons.add(block(at(bc.get(k)), Material.RED_CONCRETE, 0.5f, 0.5f, 0.5f, -0.25f, 0f, -0.25f, Color.RED));

        task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 1L, 1L);
    }

    private void sign(String marker, String mini, float scale, float yaw) {
        for (int[] m : built.marker(marker)) {
            Location l = at(m);
            if (Float.isNaN(yaw)) { text(l, mini, scale, 160, Display.Billboard.VERTICAL); continue; }
            l.setYaw(yaw);
            TextDisplay td = text(l, mini, scale, 160, Display.Billboard.FIXED);
            td.setRotation(yaw, 0);
        }
    }

    // ------------------------------------------------------------------ Animation

    private void tick() {
        t++;
        Location c = at(built.marker("holo_core").get(0));
        // Globus (alle 4 Ticks, weich interpoliert)
        if (t % 4 == 0) {
            float a = t * 0.012f, ra = -t * 0.02f, rb = t * 0.015f;
            Quaternionf qa = new Quaternionf().rotateX(0.45f).rotateY(ra), qb = new Quaternionf().rotateZ(-0.35f).rotateY(rb), qg = new Quaternionf().rotateY(a);
            spin(globe, globePts, qg, 0.32f);
            spin(ringA, ringAPts, qa, 0.45f);
            spin(ringB, ringBPts, qb, 0.3f);
            core.setInterpolationDelay(0);
            core.setInterpolationDuration(4);
            Quaternionf qc = new Quaternionf().rotateY(a * 3).rotateX(a * 2);
            Vector3f off = qc.transform(new Vector3f(-1.3f, -1.3f, -1.3f));
            core.setTransformation(new Transformation(off, qc, new Vector3f(2.6f, 2.6f, 2.6f), new Quaternionf()));
        }
        // Koi: schwimmen in Schleifen um den Globus
        if (t % 2 == 0) {
            for (int k = 0; k < koi.size(); k++) {
                List<Display> fish = koi.get(k);
                for (int s = 0; s < fish.size(); s++) {
                    int seg = Math.min(s, 8);
                    double ph = t * 0.012 + k * Math.PI - seg * 0.07;
                    double r = 17 + Math.sin(ph * 2) * 3;
                    double x = Math.cos(ph) * r, z = Math.sin(ph) * r, y = 4 + Math.sin(ph * 3 + k) * 3 + Math.sin(t * 0.2 - seg * 0.8) * 0.15;
                    double nx = -Math.sin(ph), nz = Math.cos(ph);
                    double wig = Math.sin(t * 0.25 - seg * 0.9) * 0.25 * seg / 8.0;
                    Location l = c.clone().add(x + nz * wig, y, z - nx * wig);
                    l.setYaw((float) Math.toDegrees(Math.atan2(-nx, nz)) + 180f);
                    if (s == fish.size() - 1) l = c.clone().add(Math.cos(ph - 0.08) * r, y, Math.sin(ph - 0.08) * r);
                    move(fish.get(s), l, 3);
                }
            }
        }
        // Fluggleiter
        for (int k = 0; k < cars.size(); k++) {
            double[] ln = carLanes.get(k);
            double a = ln[3] + t * ln[2];
            double r = ln[0] + Math.sin(a * 3) * 3;
            double x = Math.cos(a) * r, z = Math.sin(a) * r, y = ln[1] + Math.sin(a * 2 + ln[4]) * 2;
            double dx = -Math.sin(a) * Math.signum(ln[2]), dz = Math.cos(a) * Math.signum(ln[2]);
            Location l = c.clone().add(x, y - 36, z);
            l.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
            for (Display d : cars.get(k)) move(d, l, 2);
        }
        // Hochbahn
        double ta = t * 0.004;
        for (int k = 0; k < train.size(); k++) {
            double a = ta - k * 0.235;
            Location l = c.clone().add(Math.cos(a) * NeonCity_R_TRACK, NeonCity_Y_TRACK + 1 - 36, Math.sin(a) * NeonCity_R_TRACK);
            l.setYaw((float) Math.toDegrees(Math.atan2(Math.sin(a), Math.cos(a))));
            for (Display d : train.get(k)) move(d, l, 2);
        }
        // Luftschiff
        double ba = t * 0.0012;
        Location b = c.clone().add(Math.cos(ba) * 55, 40 + Math.sin(t * 0.01) * 1.5, Math.sin(ba) * 55);
        float byaw = (float) Math.toDegrees(Math.atan2(Math.sin(ba), Math.cos(ba)));
        b.setYaw(byaw);
        for (Display d : blimp) move(d, b, 3);
        for (int s = 0; s < blimpScreens.size(); s++) {
            TextDisplay td = blimpScreens.get(s);
            float yaw = byaw + (s == 0 ? 90f : -90f);
            Location sl = b.clone().add(Math.cos(Math.toRadians(yaw + 90)) * -3.6, -1.2, Math.sin(Math.toRadians(yaw + 90)) * -3.6);
            sl.setYaw(yaw);
            move(td, sl, 3);
            if (t % 120 == 1) {
                String[] ad = ADS[(int) (t / 120 + s) % ADS.length];
                td.text(Text.mm(ad[0] + "\n" + ad[1]));
            }
        }
        // Suchscheinwerfer schwenken
        if (t % 10 == 0) {
            for (int k = 0; k < searchlights.size(); k++) {
                BlockDisplay d = searchlights.get(k);
                double ph = t * 0.01 + k * 1.3;
                Quaternionf q = new Quaternionf().rotateY((float) (ph)).rotateX((float) (-1.0 - Math.sin(ph * 1.7) * 0.35));
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(10);
                d.setTransformation(new Transformation(q.transform(new Vector3f(-0.11f, -0.11f, 0f)), q, new Vector3f(0.22f, 0.22f, 48f), new Quaternionf()));
            }
        }
        // Warnlichter blinken
        if (t % 20 == 0) for (int k = 0; k < beacons.size(); k++) beacons.get(k).setBrightness(new Display.Brightness((t / 20 + k) % 2 == 0 ? 15 : 2, 15));
        // Hologramme drehen
        if (t % 5 == 0) for (ItemDisplay d : spinners) {
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(5);
            Quaternionf q = new Quaternionf().rotateY(t * 0.05f);
            d.setTransformation(new Transformation(new Vector3f(), q, new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf()));
        }
        // Werbung flackert ab und zu
        if (t % 7 == 0 && !ads.isEmpty() && rnd.nextDouble() < 0.4) {
            TextDisplay d = ads.get(rnd.nextInt(ads.size()));
            d.setTextOpacity((byte) (rnd.nextBoolean() ? 60 : -1));
        }
        // Regen und Zeit für Zuschauer in der Neon-Stadt
        World w = c.getWorld();
        for (Player p : w.getPlayers()) {
            Location pl = p.getLocation();
            if (Math.abs(pl.getZ() - OZ) > 200 || Math.abs(pl.getX() - OX) > 200) continue;
            if (t % 40 == 0) { p.setPlayerTime(18000, false); p.setPlayerWeather(WeatherType.DOWNFALL); }
            p.spawnParticle(Particle.FALLING_WATER, pl.clone().add(0, 8, 0), 40, 12, 4, 12, 0);
            if (t % 3 == 0) p.spawnParticle(Particle.SPLASH, pl, 10, 8, 0.1, 8, 0);
        }
    }

    private static final double NeonCity_R_TRACK = 26, NeonCity_Y_TRACK = 12;

    private void spin(List<Display> ds, List<float[]> pts, Quaternionf q, float size) {
        for (int i = 0; i < ds.size(); i++) {
            float[] p = pts.get(i);
            Vector3f v = q.transform(new Vector3f(p[0], p[1], p[2]));
            Display d = ds.get(i);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(4);
            d.setTransformation(new Transformation(new Vector3f(v.x - size / 2, v.y - size / 2, v.z - size / 2), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
        }
    }
}
