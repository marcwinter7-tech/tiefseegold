package de.marc.arena.game.stats;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Trophäenraum: jeder Matchsieg wird als Pokal (aus Block-Displays) in die Vitrinen gestellt. Gold = Sieg,
 * Amethyst = Sieg ohne verlorene Runde, Diamant = Sieg mit Secret-Karte. Die Pokale drehen sich langsam.
 */
public final class TrophyService {

    public enum Kind {
        GOLD(Material.GOLD_BLOCK, "<gradient:#FFE14D:#FFB02E>Gold-Pokal"),
        AMETHYST(Material.AMETHYST_BLOCK, "<gradient:#D58BFF:#8B5CFF>Amethyst-Pokal"),
        DIAMOND(Material.DIAMOND_BLOCK, "<gradient:#7CF3FF:#3FB8FF>Diamant-Pokal");
        final Material mat;
        final String label;
        Kind(Material mat, String label) { this.mat = mat; this.label = label; }
    }

    public record Trophy(UUID uuid, String name, String mode, long time, Kind kind) {}

    private static final String TAG = "mutationsarena_trophy";
    /** Teile eines Pokals: minX, minY, minZ, Größe X/Y/Z (Pokal-Einheiten, Fuß bei 0) und ob Sockel (dunkel). */
    private static final float[][] PARTS = {
            {-0.25f, 0f, -0.25f, 0.5f, 0.12f, 0.5f, 1},
            {-0.16f, 0.12f, -0.16f, 0.32f, 0.06f, 0.32f, 0},
            {-0.06f, 0.18f, -0.06f, 0.12f, 0.22f, 0.12f, 0},
            {-0.15f, 0.40f, -0.15f, 0.30f, 0.10f, 0.30f, 0},
            {-0.21f, 0.50f, -0.21f, 0.42f, 0.28f, 0.42f, 0},
            {-0.24f, 0.76f, -0.24f, 0.48f, 0.05f, 0.48f, 0},
            {-0.34f, 0.54f, -0.04f, 0.13f, 0.06f, 0.08f, 0},
            {-0.34f, 0.54f, -0.04f, 0.06f, 0.20f, 0.08f, 0},
            {0.21f, 0.54f, -0.04f, 0.13f, 0.06f, 0.08f, 0},
            {0.28f, 0.54f, -0.04f, 0.06f, 0.20f, 0.08f, 0},
    };

    private static TrophyService instance;
    public static TrophyService get() { return instance; }

    private final GameManager manager;
    private final File file;
    private final List<Trophy> trophies = new ArrayList<>();
    private final List<Group> groups = new ArrayList<>();
    private final List<Entity> extra = new ArrayList<>();
    private BukkitTask task;
    private float angle;
    private final List<Location> centers = new ArrayList<>();

    private record Group(List<BlockDisplay> parts, float scale, Location base) {}

    public TrophyService(GameManager manager) {
        this.manager = manager;
        this.file = new File(manager.plugin().getDataFolder(), "trophies.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (Map<?, ?> m : y.getMapList("pokale")) {
            try {
                trophies.add(new Trophy(UUID.fromString(String.valueOf(m.get("uuid"))), String.valueOf(m.get("name")),
                        String.valueOf(m.get("modus")), Long.parseLong(String.valueOf(m.get("zeit"))),
                        Kind.valueOf(String.valueOf(m.get("art")))));
            } catch (Exception ignored) {}
        }
        instance = this;
    }

    /** Neuer Pokal (Matchsieg). */
    public void add(UUID uuid, String name, String mode, Kind kind) {
        trophies.add(new Trophy(uuid, name, mode, System.currentTimeMillis(), kind));
        save();
        spawn();
    }

    public int count(UUID uuid) {
        int n = 0;
        for (Trophy t : trophies) if (t.uuid().equals(uuid)) n++;
        return n;
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Trophy t : trophies) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("uuid", t.uuid().toString());
            m.put("name", t.name());
            m.put("modus", t.mode());
            m.put("zeit", t.time());
            m.put("art", t.kind().name());
            list.add(m);
        }
        y.set("pokale", list);
        try {
            y.save(file);
        } catch (IOException e) {
            manager.plugin().getLogger().log(Level.WARNING, "trophies.yml konnte nicht gespeichert werden", e);
        }
    }

    // ------------------------------------------------------------------ Anzeige

    public void spawn() {
        clear();
        var am = ((de.marc.arena.arena.ArenaManager) manager.arenas());
        for (int li = 0; li < 2; li++) spawnIn(am.lobbyMarkers(li, "trophy"), am.lobbyMarkers(li, "trophy_center"), am.lobbyMarkers(li, "text_trophies"));
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 20L, 10L);
    }

    private void spawnIn(List<Location> slots, List<Location> center, List<Location> texts) {
        if (slots.isEmpty() || center.isEmpty()) return;
        Location mid = center.get(0);
        SimpleDateFormat df = new SimpleDateFormat("dd.MM.");
        // neueste zuerst
        for (int i = 0; i < slots.size() && i < trophies.size(); i++) {
            Trophy t = trophies.get(trophies.size() - 1 - i);
            Location at = slots.get(i);
            groups.add(build(at, t.kind(), 1.0f));
            extra.add(label(at.clone().add(0, 0.95, 0), "<white><bold>" + Text.escape(t.name()) + "</bold>\n<gray>" + Text.escape(t.mode())
                    + " · " + df.format(new Date(t.time())), 0.42f, 0));
        }
        // Mitte: großer Pokal in der Farbe des besten Pokals, darüber "Meiste Pokale"
        Kind best = Kind.GOLD;
        for (Trophy t : trophies) if (t.kind().ordinal() > best.ordinal()) best = t.kind();
        groups.add(build(mid, best, 2.4f));
        Map<UUID, Integer> counts = new HashMap<>();
        Map<UUID, String> names = new HashMap<>();
        for (Trophy t : trophies) { counts.merge(t.uuid(), 1, Integer::sum); names.put(t.uuid(), t.name()); }
        List<Map.Entry<UUID, Integer>> top = new ArrayList<>(counts.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder("<gradient:#FFE14D:#FF9E2C><bold>♛ Meiste Pokale ♛</bold></gradient>");
        String[] col = {"<#FFD700>", "<#D9E4EF>", "<#E39A5B>"};
        for (int i = 0; i < 3; i++) {
            if (i < top.size()) sb.append("\n").append(col[i]).append(i + 1).append(". ").append(Text.escape(names.get(top.get(i).getKey())))
                    .append(" <gray>· <white>").append(top.get(i).getValue());
            else sb.append("\n<dark_gray>").append(i + 1).append(". –");
        }
        sb.append("\n<dark_gray>").append(trophies.size()).append(" Pokale insgesamt");
        for (Location l : texts) extra.add(label(l, sb.toString(), 1.0f, 110));
        centers.add(mid);
    }

    public void clear() {
        for (Group g : groups) for (BlockDisplay d : g.parts()) if (d.isValid()) d.remove();
        for (Entity e : extra) if (e.isValid()) e.remove();
        groups.clear();
        extra.clear();
        centers.clear();
        World w = manager.world();
        if (w != null) for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        clear();
    }

    private Group build(Location base, Kind kind, float scale) {
        List<BlockDisplay> parts = new ArrayList<>();
        BlockData metal = kind.mat.createBlockData();
        BlockData plinth = Material.POLISHED_BLACKSTONE.createBlockData();
        Location at = base.clone();
        at.setYaw(0);
        at.setPitch(0);
        for (float[] p : PARTS) {
            BlockDisplay d = base.getWorld().spawn(at, BlockDisplay.class, b -> {
                b.setBlock(p[6] > 0 ? plinth : metal);
                b.setPersistent(false);
                b.addScoreboardTag(TAG);
                b.setBrightness(new Display.Brightness(15, 15));
                b.setTransformation(transform(p, scale, 0));
            });
            parts.add(d);
        }
        return new Group(parts, scale, base.clone());
    }

    private static Transformation transform(float[] p, float scale, float angle) {
        Quaternionf q = new Quaternionf().rotateY(angle);
        Vector3f min = new Vector3f(p[0] * scale, p[1] * scale, p[2] * scale);
        q.transform(min);
        return new Transformation(min, q, new Vector3f(p[3] * scale, p[4] * scale, p[5] * scale), new Quaternionf());
    }

    private TextDisplay label(Location at, String mini, float scale, int width) {
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.text(Text.mm(mini));
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(org.bukkit.Color.fromARGB(110, 12, 8, 24));
            if (width > 0) d.setLineWidth(width * 2);
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
        });
    }

    /** Langsame Drehung, nur wenn jemand in der Nähe ist. */
    private void tick() {
        if (groups.isEmpty()) return;
        Location c = groups.get(groups.size() - 1).base();
        boolean near = false;
        for (Player p : c.getWorld().getPlayers()) for (Location cc : centers) if (p.getLocation().distanceSquared(cc) < 45 * 45) { near = true; break; }
        if (!near) return;
        angle += (float) Math.toRadians(18);
        for (Group g : groups) {
            for (int i = 0; i < g.parts().size() && i < PARTS.length; i++) {
                BlockDisplay d = g.parts().get(i);
                if (!d.isValid()) continue;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(10);
                d.setTransformation(transform(PARTS[i], g.scale(), angle));
            }
        }
        if (Math.random() < 0.5) {
            Location b = groups.get(groups.size() - 1).base();
            b.getWorld().spawnParticle(Particle.WAX_ON, b.clone().add(0, 1.6, 0), 3, 0.6, 0.6, 0.6, 0.2);
        }
    }
}
