package de.marc.arena.arena;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaInstance;
import de.marc.arena.arena.build.BuiltArena;
import de.marc.arena.arena.event.ArenaEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.util.TriState;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * Eine aufgebaute Arena an einem Slot: Startpunkte, Feuerring mit Spieler-Border, Ereignisse,
 * Ambiente.
 */
public final class SlotInstance implements ArenaInstance {

    /** Ring bleibt so lange auf vollem Radius (Ticks). */
    static final int RING_FULL_TICKS = 35 * 20;
    /** Ab hier ist der Ring auf dem Minimalradius (Ticks). */
    static final int RING_END_TICKS = 80 * 20;

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Particle.DustOptions EMBER = new Particle.DustOptions(Color.fromRGB(255, 110, 20), 1.6f);
    private static final Particle.DustOptions EMBER_RED = new Particle.DustOptions(Color.fromRGB(220, 40, 10), 1.3f);

    private final JavaPlugin plugin;
    private final ArenaType type;
    private final BuiltArena built;
    private final int slot;
    private final World world;
    private final int ox, oy, oz;
    private final Location center;
    public final Random random = new Random();

    private final List<UUID> fighters = new ArrayList<>();
    private final Map<UUID, Integer> outsideSeconds = new HashMap<>();
    private final Map<UUID, WorldBorder> borders = new HashMap<>();
    private final Map<Block, BlockData> tempBlocks = new LinkedHashMap<>();
    private final List<Entity> tempEntities = new ArrayList<>();
    private final List<ArenaEvent> running = new ArrayList<>();
    private BukkitTask task;
    /** Kulisse und Intro der Special-Arenen, sonst null. */
    private final de.marc.arena.arena.spezial.SpecialScene scene;
    private boolean roundActive;
    private int age;
    private int nextEventAt;
    private Function<SlotInstance, ArenaEvent> lastEvent;
    private String pendingEvent;
    private final java.util.Set<String> flags = new java.util.HashSet<>();

    SlotInstance(JavaPlugin plugin, ArenaType type, BuiltArena built, int slot, World world, int ox, int oy, int oz) {
        this.plugin = plugin;
        this.type = type;
        this.built = built;
        this.slot = slot;
        this.world = world;
        this.ox = ox; this.oy = oy; this.oz = oz;
        this.center = new Location(world, ox + 0.5, oy, oz + 0.5);
        this.scene = type.special() ? new de.marc.arena.arena.spezial.SpecialScene(this) : null;
    }

    // ------------------------------------------------------------------ ArenaInstance

    @Override public ArenaInfo arena() { return type; }
    @Override public int slot() { return slot; }
    @Override public Location center() { return center.clone(); }

    public ArenaType type() { return type; }
    public BuiltArena built() { return built; }
    public World world() { return world; }
    public JavaPlugin plugin() { return plugin; }
    /** Dauerregel der Special-Arena (Rand, der versinkt o. Ä.). */
    private de.marc.arena.arena.event.MapRule rule;

    public int age() { return age; }
    public boolean roundActive() { return roundActive; }

    @Override
    public List<Location> spawns(int side, int sides, int count) {
        List<Location> out = new ArrayList<>();
        for (double[] s : built.spawns(side, Math.max(2, sides), Math.max(1, count)))
            out.add(new Location(world, ox + s[0], oy + s[1] + 0.05, oz + s[2], (float) s[3], 0f));
        return out;
    }

    @Override
    public boolean contains(Location l) {
        if (l == null || l.getWorld() == null || !l.getWorld().equals(world)) return false;
        double dx = l.getX() - center.getX(), dz = l.getZ() - center.getZ();
        // Kippstadt hat eine zweite Bühne weit über der ersten
        boolean two = scene != null && scene.stageUp() > 0;
        int r = two ? 68 : type.special() ? 60 : 41;
        return dx * dx + dz * dz <= r * r && l.getY() >= oy - 45 && l.getY() <= oy + 75 + (two ? scene.stageUp() + 20 : 0);
    }

    @Override
    public double ringRadius() {
        double full = type.design().playRadius();
        if (!roundActive || age <= RING_FULL_TICKS) return full;
        double min = type.design().ringMin();
        if (age >= RING_END_TICKS) return min;
        double t = (age - RING_FULL_TICKS) / (double) (RING_END_TICKS - RING_FULL_TICKS);
        return full + (min - full) * t;
    }

    @Override
    public boolean insideRing(Location l) {
        if (l == null || l.getWorld() == null || !l.getWorld().equals(world)) return false;
        double dx = l.getX() - center.getX(), dz = l.getZ() - center.getZ();
        double r = ringRadius();
        return dx * dx + dz * dz <= r * r;
    }

    @Override
    public Location randomPointInRing() {
        double r = Math.max(1.5, ringRadius() - 1.5);
        for (int attempt = 0; attempt < 24; attempt++) {
            int[] c = built.randomFloor(random, r);
            Block feet = world.getBlockAt(ox + c[0], oy + c[1], oz + c[2]);
            Block below = feet.getRelative(0, -1, 0);
            if (below.getType().isSolid() && feet.isPassable() && feet.getRelative(0, 1, 0).isPassable()
                    && !feet.isLiquid())
                return feet.getLocation().add(0.5, 0.0, 0.5);
        }
        int[] c = built.centerCell();
        return new Location(world, ox + c[0] + 0.5, oy + c[1], oz + c[2] + 0.5);
    }

    @Override public double voidY() { return oy - type.design().voidDepth(); }

    /** Weltposition zu relativen Arena-Koordinaten. */
    public Location rel(double x, double y, double z) { return new Location(world, ox + x, oy + y, oz + z); }

    public Block relBlock(int x, int y, int z) { return world.getBlockAt(ox + x, oy + y, oz + z); }

    // ------------------------------------------------------------------ Special-Arenen

    public de.marc.arena.arena.spezial.SpecialScene scene() { return scene; }

    @Override public int playIntro(Collection<Player> players, Runnable done) { return scene == null ? 0 : scene.playIntro(players, done); }
    @Override public double ringMin() { return type.design().ringMin(); }
    @Override public void skipIntro() { if (scene != null) scene.endIntro(true); }
    @Override public void cancelIntro() { if (scene != null) scene.endIntro(false); }
    @Override public void joinIntro(Player p) { if (scene != null) scene.join(p); }

    /** Slot wird frei: Runde beenden und Kulisse abbauen. */
    void dispose() {
        stopRound();
        if (scene != null) scene.dispose();
    }

    // ------------------------------------------------------------------ Runde

    @Override
    public void startRound(Collection<Player> players) {
        stopRound();
        fighters.clear();
        for (Player p : players) fighters.add(p.getUniqueId());
        roundActive = true;
        age = 0;
        nextEventAt = (16 + random.nextInt(6)) * 20;
        lastEvent = null;
        for (Player p : players) {
            applyAmbience(p);
            WorldBorder wb = Bukkit.createWorldBorder();
            wb.setCenter(center.getX(), center.getZ());
            double size = type.design().playRadius() * 2.0;
            wb.setSize(size + 0.6);
            // leicht schrumpfend => der Client färbt die Wand rot
            wb.changeSize(size, (long) (RING_FULL_TICKS / 20) * 20L);
            wb.setWarningDistance(3);
            wb.setWarningTimeTicks(0);
            wb.setDamageAmount(0);
            wb.setDamageBuffer(1000);
            if (edge() || fold()) continue;   // hier bricht der Boden weg, keine Feuerwand
            // Special-Arenen: Ring-Wand erst zeigen, wenn sie gleich zugeht, damit der Himmel frei bleibt
            if (scene == null) p.setWorldBorder(wb);
            borders.put(p.getUniqueId(), wb);
        }
        ArenaEffects.onRoundStart(this);
        rule = scene == null ? null : de.marc.arena.arena.event.MapRule.of(this);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    @Override
    public void stopRound() {
        if (task != null) { task.cancel(); task = null; }
        for (ArenaEvent e : running) {
            try { e.dispose(); } catch (Throwable t) { plugin.getLogger().warning("Ereignis-Abbruch: " + t); }
        }
        running.clear();
        if (urgent != null) { urgent.dispose(); urgent = null; }
        shielded.clear();
        resting.clear();
        rule = null;
        pendingEvent = null;
        flags.clear();
        restoreTempBlocks();
        for (Entity e : tempEntities) if (e.isValid()) e.remove();
        tempEntities.clear();
        for (UUID id : fighters) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            p.setWorldBorder(null);
            p.setVisualFire(TriState.NOT_SET);
            // Wer noch in der Arena steht, behält ihre Tageszeit; draußen übernimmt die Lobby (ArenaManager)
            if (contains(p.getLocation())) applyAmbience(p);
            else { p.resetPlayerTime(); p.resetPlayerWeather(); }
        }
        borders.clear();
        outsideSeconds.clear();
        fighters.clear();
        roundActive = false;
        age = 0;
    }

    public void applyAmbience(Player p) {
        p.setPlayerTime(type.design().time(), false);
        p.setPlayerWeather("downfall".equals(type.design().weather()) ? WeatherType.DOWNFALL : WeatherType.CLEAR);
    }

    /** Lebende, kämpfende Spieler (online, im Arena-Bereich, kein Zuschauer). */
    public List<Player> fighters() {
        List<Player> out = new ArrayList<>();
        for (UUID id : fighters) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline() && p.getGameMode() != GameMode.SPECTATOR && !p.isDead() && contains(p.getLocation()))
                out.add(p);
        }
        return out;
    }

    /** Alle Spieler, die die Arena gerade sehen (Kämpfer und Zuschauer). */
    public List<Player> viewers() {
        List<Player> out = new ArrayList<>();
        for (Player p : world.getPlayers()) if (contains(p.getLocation())) out.add(p);
        return out;
    }

    // ------------------------------------------------------------------ Hilfen für Ereignisse

    /** Setzt einen Block vorübergehend (ohne Physik); stopRound/restore stellt das Original her. */
    public void setTemp(Block b, BlockData data) {
        tempBlocks.putIfAbsent(b, b.getBlockData());
        b.setBlockData(data, false);
    }

    /** Stellt einen vorübergehend gesetzten Block wieder her. */
    public void restoreTemp(Block b) {
        BlockData orig = tempBlocks.remove(b);
        if (orig != null) b.setBlockData(orig, false);
    }

    public boolean isTemp(Block b) { return tempBlocks.containsKey(b); }

    private void restoreTempBlocks() {
        for (Map.Entry<Block, BlockData> e : tempBlocks.entrySet()) e.getKey().setBlockData(e.getValue(), false);
        tempBlocks.clear();
    }

    public void trackEntity(Entity e) { tempEntities.add(e); }

    /** Actionbar-Meldung + Ton an alle Zuschauer/Kämpfer der Arena. */
    public void announce(String miniMessage, Sound sound, float pitch) {
        Component c = MM.deserialize(miniMessage);
        for (Player p : viewers()) {
            p.sendActionBar(c);
            if (sound != null) p.playSound(p.getLocation(), sound, 0.9f, pitch);
        }
    }

    /** Ein Ereignis (oder eine Arena-Laune) nach Id auslösen, sobald kein anderes läuft. */
    @Override
    public boolean triggerEvent(String id) {
        if (!roundActive || !ArenaEffects.knows(id)) return false;
        if (id.startsWith("kopfgeld:")) {
            // Kopfgeld läuft parallel zu den anderen Ereignissen (markiert nur einen Spieler)
            ArenaEvent ev = ArenaEffects.create(id, this);
            if (ev != null) running.add(ev);
            return ev != null;
        }
        pendingEvent = id;
        return true;
    }

    /** Laufendes Ereignis-Flag (z. B. "blutmond") – für Kampfregeln im Spielmodul. */
    @Override
    public boolean hasFlag(String flag) { return flags.contains(flag); }

    private final Set<UUID> shielded = new HashSet<>(), resting = new HashSet<>();
    private ArenaEvent urgent;

    @Override public boolean rescue(Player p) { return roundActive && rule != null && !shielded(p) && rule.rescue(p); }
    @Override public boolean shielded(Player p) { return shielded.contains(p.getUniqueId()); }
    @Override public boolean resting(Player p) { return resting.contains(p.getUniqueId()); }
    public void shield(Player p, boolean on) { if (on) shielded.add(p.getUniqueId()); else shielded.remove(p.getUniqueId()); }
    public void rest(Player p, boolean on) { if (on) resting.add(p.getUniqueId()); else resting.remove(p.getUniqueId()); }

    /** Ereignis im nächsten Takt starten; ein laufendes wird dafür beendet. */
    public void startNow(ArenaEvent e) { urgent = e; }

    public void setFlag(String flag, boolean on) { if (on) flags.add(flag); else flags.remove(flag); }

    /** Partikel an alle Betrachter in Sichtweite senden. */
    public <T> void particle(Particle particle, Location l, int count, double dx, double dy, double dz, double speed, T data) {
        for (Player p : viewers()) {
            if (p.getLocation().distanceSquared(l) > 56 * 56) continue;
            p.spawnParticle(particle, l, count, dx, dy, dz, speed, data);
        }
    }

    public void particle(Particle particle, Location l, int count, double dx, double dy, double dz, double speed) {
        particle(particle, l, count, dx, dy, dz, speed, null);
    }

    // ------------------------------------------------------------------ Takt

    private void tick() {
        age++;
        try {
            ringTick();
            eventTick();
            if (age % 10 == 0) ambientTick();
            ArenaEffects.onTick(this);
            if (rule != null) rule.tick(age);
        } catch (Throwable t) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "Fehler im Arena-Takt", t);
        }
    }

    private void ringTick() {
        double r = ringRadius();
        if (age == RING_FULL_TICKS) {
            announce(fold() ? "<gradient:#ffd08a:#5fa8ff><bold>Die Straßen am Rand klappen hoch!</bold></gradient>" : edge() ? "<gradient:#ffd08a:#ff7a1a><bold>Der Rand bricht weg!</bold></gradient>" : "<gradient:#ff8a00:#ff2a00><bold>Der Feuerring zieht sich zusammen!</bold></gradient>",
                    fold() ? Sound.BLOCK_PISTON_EXTEND : Sound.ENTITY_BLAZE_SHOOT, 0.6f);
            if (!fold()) for (Player p : fighters()) p.playSound(p.getLocation(), Sound.BLOCK_FIRE_AMBIENT, 1f, 0.7f);
            int seconds = (RING_END_TICKS - RING_FULL_TICKS) / 20;
            for (WorldBorder wb : borders.values())
                wb.changeSize(type.design().ringMin() * 2, (long) (seconds) * 20L);
        } else if (age == RING_END_TICKS) {
            // weiter minimal schrumpfen, damit die Wand rot bleibt
            for (WorldBorder wb : borders.values()) {
                wb.setSize(type.design().ringMin() * 2 + 0.5);
                wb.changeSize(type.design().ringMin() * 2, (long) (600) * 20L);
            }
        } else if (age == RING_FULL_TICKS - 100) {
            if (scene != null) for (Map.Entry<UUID, WorldBorder> e : borders.entrySet()) { Player p = Bukkit.getPlayer(e.getKey()); if (p != null && fighters().contains(p)) p.setWorldBorder(e.getValue()); }
            announce(fold() ? "<#ffb347>Die Straßen am Rand klappen in <bold>5</bold> Sekunden hoch …" : edge() ? "<#ffb347>Der Rand bricht in <bold>5</bold> Sekunden weg …" : "<#ffb347>Der Feuerring schließt sich in <bold>5</bold> Sekunden …", Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f);
        }
        if (edge()) scene.crumble(r, age);
        else if (age % 4 == 0 && !fold()) flameWall(r);
        if (age % 20 == 0) burnOutside(r);
    }

    /** Hinweis für alle, die außerhalb des Kampfplatzes stehen (MiniMessage). */
    @Override public String ringWarning() {
        return fold() ? "<#FFB45C>⚠ HIER KLAPPT DIE STRASSE HOCH! <gray>Zurück auf den Platz!" : edge() ? "<#FF6B3B>⚠ HIER BRICHT ALLES WEG! <gray>Zurück in die Mitte!" : "<#FF6B3B>🔥 DU STEHST IM FEUERRING! <gray>Zurück in die Mitte!";
    }

    private boolean fold() { return scene != null && scene.foldingEdge(); }
    private boolean edge() { return scene != null && scene.crumblingEdge(); }

    /** Flammenwand am Ringrand – nur an Spieler in Sichtweite, Abstand der Säulen je nach Umfang. */
    private void flameWall(double r) {
        List<Player> view = viewers();
        if (view.isEmpty()) return;
        double circumference = 2 * Math.PI * r;
        int points = Math.max(12, (int) (circumference / 1.5));
        double phase = (age / 4 % 2) * 0.5;
        double baseY = oy + type.design().spawnY();
        double height = Math.max(4, Math.min(10, type.design().maxY() - type.design().spawnY()));
        for (int i = 0; i < points; i++) {
            double a = (i + phase) * Math.PI * 2 / points;
            double x = center.getX() + Math.cos(a) * r, z = center.getZ() + Math.sin(a) * r;
            for (Player p : view) {
                Location pl = p.getLocation();
                double dx = pl.getX() - x, dz = pl.getZ() - z;
                if (dx * dx + dz * dz > 44 * 44) continue;
                double y = Math.max(baseY - 2, Math.min(pl.getY(), baseY + height)) + 0.8;
                p.spawnParticle(Particle.FLAME, x, y, z, 3, 0.12, 1.3, 0.12, 0.012);
                if ((i + age / 4) % 3 == 0)
                    p.spawnParticle(Particle.DUST, x, y + random.nextDouble() * 2.5 - 0.5, z, 1, 0.1, 0.6, 0.1, 0, i % 2 == 0 ? EMBER : EMBER_RED);
                if ((i + age) % 23 == 0) p.spawnParticle(Particle.LAVA, x, y - 0.5, z, 1, 0.1, 0.1, 0.1, 0);
                if ((i + age / 4) % 7 == 0) p.spawnParticle(Particle.LARGE_SMOKE, x, y + 2.8, z, 1, 0.1, 0.4, 0.1, 0.01);
            }
        }
    }

    private void burnOutside(double r) {
        for (Player p : fighters()) {
            Location l = p.getLocation();
            double dx = l.getX() - center.getX(), dz = l.getZ() - center.getZ();
            /* Wer auf Zug oder Bahn mitfährt, ist mit Absicht draußen: kein Randschaden */
            if (dx * dx + dz * dz > r * r && !(p.getVehicle() instanceof org.bukkit.entity.ItemDisplay)) {
                int s = outsideSeconds.merge(p.getUniqueId(), 1, Integer::sum);
                double dmg = s <= 3 ? 1.0 : s <= 6 ? 2.0 : 4.0;
                if (!fold()) p.setVisualFire(TriState.TRUE);
                p.damage(dmg);
                p.sendActionBar(MM.deserialize(fold() ? "<red><bold>Hier klappt die Straße hoch!</bold> <gray>Zurück auf den Platz!" : edge() ? "<red><bold>Hier bricht alles weg!</bold> <gray>Zurück in die Mitte!" : "<red><bold>🔥 Du stehst im Feuerring!</bold> <gray>Zurück in die Mitte!"));
                p.playSound(l, fold() ? Sound.BLOCK_GRINDSTONE_USE : Sound.ENTITY_PLAYER_HURT_ON_FIRE, 0.8f, 1f);
            } else if (outsideSeconds.remove(p.getUniqueId()) != null) {
                p.setVisualFire(TriState.NOT_SET);
            }
        }
    }

    private void eventTick() {
        if (urgent != null) {
            for (ArenaEvent e : new ArrayList<>(running)) if (!(e instanceof de.marc.arena.arena.event.BountyEvent)) { e.dispose(); running.remove(e); }
            running.add(urgent);
            urgent = null;
            nextEventAt = Math.max(nextEventAt, age + 24 * 20);
        }
        // Über eine Kopie iterieren: Ereignisse dürfen beim Ticken neue Ereignisse starten
        // oder die Runde beenden (stopRound leert 'running') – sonst ConcurrentModificationException.
        for (ArenaEvent e : new ArrayList<>(running)) {
            boolean go;
            try { go = e.tick(); } catch (Throwable t) { plugin.getLogger().warning("Ereignis-Fehler: " + t); go = false; }
            if (!go) {
                try { e.restore(); } catch (Throwable ignored) {}
                running.remove(e);
            }
        }
        boolean busy = running.stream().anyMatch(e -> !(e instanceof de.marc.arena.arena.event.BountyEvent));
        if (pendingEvent != null && !busy && !fighters().isEmpty()) {
            String id = pendingEvent;
            pendingEvent = null;
            ArenaEvent ev = ArenaEffects.create(id, this);
            if (ev != null) running.add(ev);
            nextEventAt = Math.max(nextEventAt, age + 20 * 20);
            return;
        }
        List<Function<SlotInstance, ArenaEvent>> evs = type.events();
        if (evs.isEmpty() || age < nextEventAt) return;
        // Ein Ereignis nach dem anderen, nicht mehr in den letzten Sekunden mit Minimalring
        if (!busy && fighters().size() >= 1) {
            Function<SlotInstance, ArenaEvent> pick = evs.get(random.nextInt(evs.size()));
            if (evs.size() > 1 && pick == lastEvent) pick = evs.get((evs.indexOf(pick) + 1) % evs.size());
            lastEvent = pick;
            ArenaEvent ev = pick.apply(this);
            if (ev != null) running.add(ev);
        }
        nextEventAt = age + (24 + random.nextInt(10)) * 20;
    }

    private void ambientTick() {
        List<ArenaType.Ambient> amb = type.ambient();
        if (amb.isEmpty()) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (Player p : viewers()) {
            Location l = p.getLocation();
            for (ArenaType.Ambient a : amb) {
                for (int i = 0; i < a.count(); i++) {
                    double x = l.getX() + (r.nextDouble() * 2 - 1) * a.spread();
                    double y = l.getY() + r.nextDouble() * 6 - 1;
                    double z = l.getZ() + (r.nextDouble() * 2 - 1) * a.spread();
                    p.spawnParticle(a.particle(), x, y, z, 1, 0, 0, 0, a.speed());
                }
            }
        }
    }
}
