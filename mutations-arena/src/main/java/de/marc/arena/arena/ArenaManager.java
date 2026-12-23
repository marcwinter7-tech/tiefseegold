package de.marc.arena.arena;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaInstance;
import de.marc.arena.api.ArenaService;
import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.BuiltArena;
import de.marc.arena.arena.build.Designs;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Welt, Lobby, Arenen, Rotation. Baut Arenen über mehrere Ticks und verwaltet die Instanzen je Slot.
 */
public class ArenaManager implements ArenaService {

    public static final String WORLD_NAME = "mutationsarena";
    /** Lobby über der Wolkenschicht (Wolken bei y≈192). Frühere Fassungen lagen bei 100. */
    static final int LOBBY_Y = 230;
    static final int OLD_LOBBY_Y = 100;
    static final int ARENA_Y = 100;
    static final String DECO_TAG = "mutationsarena_deko";

    private final JavaPlugin plugin;
    private final BlockPlacer placer;
    private final Map<String, ArenaType> types = new LinkedHashMap<>();
    private final Map<String, ArenaType> specials = new LinkedHashMap<>();
    /** Höhe, auf der der Slot zuletzt bebaut wurde (Special-Arenen liegen tiefer). */
    private final int[] slotY = {ARENA_Y, ARENA_Y, ARENA_Y, ARENA_Y};
    private final boolean[] wide = new boolean[4];
    private final Map<String, CompletableFuture<BuiltArena>> builds = new ConcurrentHashMap<>();
    private final SlotInstance[] instances = new SlotInstance[4];
    private final long[][] slotKeys = new long[4][];
    private final ArenaDesign lobbyDesign = Designs.lobby();
    private final Deque<ArenaType> bag = new ArrayDeque<>();
    private ArenaType lastRotation;
    private World world;
    private BuiltArena lobby;
    private BukkitTask lobbyTask;

    public ArenaManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.placer = new BlockPlacer(plugin);
        for (ArenaDesign d : Designs.arenas()) types.put(d.id(), ArenaEffects.typeFor(d));
        for (ArenaDesign d : Designs.specials()) specials.put(d.id(), ArenaEffects.typeFor(d));
    }

    // ------------------------------------------------------------------ Start

    @Override
    public void init(Runnable onReady) {
        world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            world = new WorldCreator(WORLD_NAME).generator(new VoidGenerator()).type(WorldType.FLAT)
                    .generateStructures(false).createWorld();
        }
        setupRules(world);
        // Alle Baupläne im Hintergrund vorberechnen (reine Java-Rechnung, ohne Welt-Zugriff)
        for (ArenaType t : types.values()) built(t);
        for (ArenaType t : specials.values()) built(t);
        CompletableFuture<BuiltArena> lobbyFuture = CompletableFuture.supplyAsync(lobbyDesign::create);
        lobbyFuture.whenComplete((b, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) {
                plugin.getLogger().log(Level.SEVERE, "Lobby konnte nicht berechnet werden", err);
                onReady.run();
                return;
            }
            lobby = b;
            keepChunksLoaded();
            // Reste früherer Läufe entfernen (gespeicherte Positionen je Slot)
            for (int i = 0; i < 4; i++) {
                long[] old = loadKeys("slot" + i);
                slotY[i] = loadSlotY(i);
                if (old != null && old.length > 0) {
                    int s = i;
                    placer.submit(new BlockPlacer.Job(world, slotX(i), slotY[i], 0, old, null, () -> saveKeys("slot" + s, new long[0])));
                }
            }
            long[] oldLobby = loadKeys("lobby");
            int oldY = loadLobbyY();
            if (oldLobby != null && oldLobby.length > 0 && oldY != LOBBY_Y) {
                // Lobby ist umgezogen: alte Blöcke an der alten Höhe abräumen
                placer.submit(new BlockPlacer.Job(world, 0, oldY, 0, oldLobby, null, () -> {}));
                oldLobby = null;
            }
            placer.submit(new BlockPlacer.Job(world, 0, LOBBY_Y, 0, oldLobby, lobby, () -> {
                saveKeys("lobby", lobby.keys);
                saveLobbyY();
                plugin.getLogger().info("MutationsArena: Lobby fertig (" + lobby.size() + " Blöcke).");
                // Zweite Lobby: Drachenzitadelle (dauerhaft, abwechselnd aktiv)
                CompletableFuture.supplyAsync(() -> new de.marc.arena.arena.build.designs.DragonCitadel().create()).whenComplete((b2, err2) -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (err2 != null) plugin.getLogger().log(Level.SEVERE, "Drachenzitadelle konnte nicht berechnet werden", err2);
                    Runnable finish = () -> {
                        loadActiveLobby();
                        spawnLobbyDeco();
                        world.setSpawnLocation(lobbySpawn());
                        startLobbyGuard();
                        onReady.run();
                    };
                    if (b2 == null) { finish.run(); return; }
                    lobby2 = b2;
                    ticketArea(L2X, L2Z, 112);
                    placer.submit(new BlockPlacer.Job(world, L2X, LOBBY_Y, L2Z, loadKeys("lobby2"), lobby2, () -> {
                        saveKeys("lobby2", lobby2.keys);
                        plugin.getLogger().info("MutationsArena: Drachenzitadelle fertig (" + lobby2.size() + " Blöcke).");
                        finish.run();
                    }));
                }));
            }));
        }));
    }

    private void setupRules(World w) {
        set(w, GameRules.SPAWN_MOBS, false);
        set(w, GameRules.SPAWN_MONSTERS, false);
        set(w, GameRules.ADVANCE_TIME, false);
        set(w, GameRules.ADVANCE_WEATHER, false);
        set(w, GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0);
        set(w, GameRules.MOB_GRIEFING, false);
        set(w, GameRules.KEEP_INVENTORY, true);
        set(w, GameRules.IMMEDIATE_RESPAWN, true);
        set(w, GameRules.SHOW_ADVANCEMENT_MESSAGES, false);
        set(w, GameRules.NATURAL_HEALTH_REGENERATION, false);
        set(w, GameRules.SHOW_DEATH_MESSAGES, false);
        set(w, GameRules.RESPAWN_RADIUS, 0);
        set(w, GameRules.BLOCK_DROPS, false);
        set(w, GameRules.ENTITY_DROPS, false);
        set(w, GameRules.MOB_DROPS, false);
        set(w, GameRules.RANDOM_TICK_SPEED, 0);          // Eis schmilzt nicht, Korallen sterben nicht, Gras breitet sich nicht aus
        set(w, GameRules.SPAWN_PHANTOMS, false);
        set(w, GameRules.SPAWN_PATROLS, false);
        set(w, GameRules.SPAWN_WANDERING_TRADERS, false);
        set(w, GameRules.SPREAD_VINES, false);
        set(w, GameRules.WATER_SOURCE_CONVERSION, false);
        set(w, GameRules.LAVA_SOURCE_CONVERSION, false);
        set(w, GameRules.PROJECTILES_CAN_BREAK_BLOCKS, false);
        w.setTime(6000);
        w.setStorm(false);
        w.setThundering(false);
        w.setDifficulty(Difficulty.NORMAL);
        w.setAutoSave(true);
    }

    private static <T> void set(World w, GameRule<T> rule, T value) {
        try { w.setGameRule(rule, value); } catch (Throwable ignored) { /* Regel in dieser Version nicht vorhanden */ }
    }

    private void keepChunksLoaded() {
        ticketArea(0, 0, 104);   // Lobby samt Himmels-Displays (Planeten, Wolken, Polarlicht)
        for (int i = 0; i < 4; i++) ticketArea(slotX(i), 0, 58);
    }

    private void ticketArea(int cx, int cz, int r) {
        for (int x = (cx - r) >> 4; x <= (cx + r) >> 4; x++)
            for (int z = (cz - r) >> 4; z <= (cz + r) >> 4; z++) world.addPluginChunkTicket(x, z, plugin);
    }

    static int slotX(int slot) { return 1000 * (slot + 1); }

    private CompletableFuture<BuiltArena> built(ArenaType t) {
        return builds.computeIfAbsent(t.id(), id -> CompletableFuture.supplyAsync(() -> t.design().create()));
    }

    // ------------------------------------------------------------------ Lobby

    @Override public World world() { return world; }

    // ------------------------------------------------------------------ Zwei Lobbys (Sternwarte / Drachenzitadelle)

    /** Lage der Drachenzitadelle. */
    public static final int L2X = 0, L2Z = -6000;
    private BuiltArena lobby2;
    /** 0 = Sternwarte, 1 = Drachenzitadelle. */
    private int activeLobby;

    private BuiltArena lobbyOf(int i) { return i == 1 && lobby2 != null ? lobby2 : lobby; }
    private int baseX(int i) { return i == 1 && lobby2 != null ? L2X : 0; }
    private int baseZ(int i) { return i == 1 && lobby2 != null ? L2Z : 0; }

    public int activeLobby() { return lobby2 == null ? 0 : activeLobby; }
    public String activeLobbyName() { return activeLobby() == 1 ? "Drachenzitadelle" : "Sternwarte"; }
    public BuiltArena citadel() { return lobby2; }

    /** Wechselt die aktive Lobby (Sternwarte ↔ Drachenzitadelle). */
    public void switchLobby() {
        if (lobby2 == null) return;
        activeLobby = 1 - activeLobby;
        try { java.nio.file.Files.writeString(keyFile("lobby-aktiv").toPath(), String.valueOf(activeLobby)); } catch (Exception ignored) {}
        world.setSpawnLocation(lobbySpawn());
        zones.clear();
    }

    private void loadActiveLobby() {
        try { activeLobby = Integer.parseInt(java.nio.file.Files.readString(keyFile("lobby-aktiv").toPath()).trim()) == 1 ? 1 : 0; }
        catch (Exception e) { activeLobby = 0; }
    }

    /** Welche Lobby liegt an diesem Ort? -1 = keine. */
    public int lobbyAt(Location l) {
        if (l == null || world == null || l.getWorld() == null || !l.getWorld().equals(world) || l.getY() <= 30) return -1;
        if (l.getX() * l.getX() + l.getZ() * l.getZ() <= 90 * 90) return 0;
        double dx = l.getX() - L2X, dz = l.getZ() - L2Z;
        if (lobby2 != null && dx * dx + dz * dz <= 125 * 125) return 1;
        return -1;
    }

    @Override
    public List<Location> lobbyMarkers(String name) {
        List<Location> out = new ArrayList<>();
        if (lobby == null) return out;
        int a = activeLobby();
        for (int i : new int[]{a, 1 - a}) {
            BuiltArena b = lobbyOf(i);
            if (b == null || (i == 1 && lobby2 == null)) continue;
            for (int[] m : b.marker(name)) out.add(new Location(world, baseX(i) + m[0] + 0.5, LOBBY_Y + m[1], baseZ(i) + m[2] + 0.5));
            if (!out.isEmpty()) break;   // nur die aktive Lobby – außer sie hat diese Markierung nicht
        }
        return out;
    }

    /** Markierungen einer bestimmten Lobby (0 Sternwarte, 1 Drachenzitadelle). */
    public List<Location> lobbyMarkers(int i, String name) {
        List<Location> out = new ArrayList<>();
        BuiltArena b = lobbyOf(i);
        if (b == null || (i == 1 && lobby2 == null)) return out;
        for (int[] m : b.marker(name)) out.add(new Location(world, baseX(i) + m[0] + 0.5, LOBBY_Y + m[1], baseZ(i) + m[2] + 0.5));
        return out;
    }

    @Override
    public Location lobbySpawn() { return lobbySpawn(activeLobby()); }

    public Location lobbySpawn(int i) {
        BuiltArena b = lobbyOf(i);
        List<int[]> m = b != null ? b.marker("spawn") : List.of();
        if (!m.isEmpty()) {
            int[] s = m.get(0);
            return new Location(world, baseX(i) + s[0] + 0.5, LOBBY_Y + s[1], baseZ(i) + s[2] + 0.5, 180f, 0f);
        }
        return new Location(world, 0.5, LOBBY_Y + 1, 8.5, 180f, 0f);
    }

    @Override
    public boolean isInLobby(Location l) { return lobbyAt(l) >= 0; }

    @Override
    public void applyLobbyAmbience(Player p) {
        boolean citadel = lobbyAt(p.getLocation()) == 1;
        p.setPlayerTime(citadel ? 12900 : lobbyDesign.time(), false);
        p.setPlayerWeather(WeatherType.CLEAR);
        p.setWorldBorder(null);   // keine sichtbare Grenze in der Lobby (Rand und Absturz-Schutz reichen)
    }

    /** Zuletzt angewandte Umgebung je Spieler: "lobby", "slot0".."slot3" oder "". */
    private final Map<java.util.UUID, String> zones = new java.util.HashMap<>();

    /**
     * Tageszeit und Wetter beim Wechsel zwischen Lobby und Arenen: Lobby immer Nacht (Sternwarte),
     * jede Arena mit ihrer eigenen Zeit (z. B. Friedhof Nacht, Pharaonengrab Tag). Nur beim Wechsel –
     * so bleiben Event-Zeiten (Blutmond) innerhalb einer Arena unangetastet.
     */
    private void syncZone(Player p, Location l) {
        if (de.marc.arena.arena.spezial.SpecialScene.watching(p)) return;   // Intro setzt die Tageszeit selbst
        String zone = "";
        SlotInstance inst = null;
        int li = lobbyAt(l);
        if (li >= 0) zone = "lobby" + li;
        else for (int i = 0; i < 4; i++) if (instances[i] != null && instances[i].contains(l)) { zone = "slot" + i; inst = instances[i]; break; }
        if (zone.isEmpty() || zone.equals(zones.get(p.getUniqueId()))) return;
        zones.put(p.getUniqueId(), zone);
        if (inst != null) inst.applyAmbience(p);
        else applyLobbyAmbience(p);
    }

    /** Wer in der Lobby herunterfällt, landet wieder am Spawn. */
    private void startLobbyGuard() {
        if (lobbyTask != null) lobbyTask.cancel();
        lobbyTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            java.util.Set<java.util.UUID> seen = new java.util.HashSet<>();
            for (Player p : world.getPlayers()) {
                Location l = p.getLocation();
                if (l.getX() * l.getX() + l.getZ() * l.getZ() < 120 * 120 && l.getY() < LOBBY_Y - 30)
                    p.teleport(lobbySpawn());
                double dx2 = l.getX() - L2X, dz2 = l.getZ() - L2Z;
                if (lobby2 != null && dx2 * dx2 + dz2 * dz2 < 150 * 150 && l.getY() < LOBBY_Y - 95)
                    p.teleport(lobbySpawn());
                seen.add(p.getUniqueId());
                syncZone(p, l);
            }
            zones.keySet().retainAll(seen);
        }, 20L, 10L);
    }

    private int decoLobby;

    private void spawnLobbyDeco() {
        for (Entity e : world.getNearbyEntities(new Location(world, 0, LOBBY_Y, 0), 80, 60, 80))
            if (e.getScoreboardTags().contains(DECO_TAG)) e.remove();
        if (lobby2 != null) for (Entity e : world.getNearbyEntities(new Location(world, L2X, LOBBY_Y, L2Z), 120, 80, 120))
            if (e.getScoreboardTags().contains(DECO_TAG)) e.remove();
        for (int i = 0; i < (lobby2 != null ? 2 : 1); i++) { decoLobby = i; spawnDecoFor(); }
        decoLobby = 0;
    }

    private void spawnDecoFor() {
        MiniMessage mm = MiniMessage.miniMessage();
        text("text_shop", "<gradient:#ffd36b:#ff9e2c><bold>⛃ Händler</bold></gradient>\n<gray>Rechtsklick auf den Smaragd</gray>", mm);
        text("text_altar", "<gradient:#d38bff:#7a5cff><bold>✦ Altar der Mutationen</bold></gradient>\n<gray>Hier wird gezogen</gray>", mm);
        text("text_ruhm", "<gradient:#fff2a8:#ffc400><bold>♛ Ruhmeshalle</bold></gradient>", mm);
        text("text_arena", "<gradient:#ff7a3c:#ff2a2a><bold>⚔ Zu den Arenen</bold></gradient>", mm);
        text("text_museum", "<gradient:#C58BFF:#4DFFF3><bold>✦ Mutations-Museum</bold></gradient>\n<gray>Die Treppe hinunter in den Inselkern</gray>", mm);
        text("text_museum_hall", "<gradient:#FFE14D:#FF6BD5:#4DFFF3><bold>MUTATIONS-MUSEUM</bold></gradient>\n<gray>Deine gezogenen Mutationen · Rechtsklick für Details</gray>", mm);
        text("text_museum_secret", "<gradient:#FF6BD5:#FFE14D:#7CFF8A:#4DFFF3:#8B7BFF><bold>✦ SECRET ✦</bold></gradient>", mm);
        text("text_museum_divine", "<gradient:#FFFFFF:#FFE9A8:#FFC94D><bold>☀ GÖTTLICH ☀</bold></gradient>", mm);
        text("text_museum_glitch", "<gradient:#35F2FF:#FFFFFF:#FF3EC8><bold>▚ GLITCH ▞</bold></gradient>", mm);
        text("text_museum_evolution", "<gradient:#D6FFE9:#4FE0AE:#FFE07A><bold>❀ EVOLUTION ❀</bold></gradient>", mm);
        text("text_museum_cursed", "<gradient:#D6FF9A:#8BFF3A:#2E5E12><bold>☠ VERFLUCHT ☠</bold></gradient>", mm);
        if (decoLobby == 1) text("text_parkour", "<gradient:#FFE14D:#FF6A00><bold>✦ Drachenspirale ✦</bold></gradient>\n<gray>Jump & Run um das Drachenherz · auf die Platte treten", mm);
        else text("text_parkour", "<gradient:#C58BFF:#4DFFF3><bold>✦ Sternenpfad ✦</bold></gradient>\n<gray>Jump & Run über die Inseln · auf die Platte treten", mm);
        text("text_trophy_room", "<gradient:#FFE14D:#FF9E2C><bold>🏆 Trophäenraum</bold></gradient>\n<gray>Jeder Matchsieg bekommt einen Pokal", mm);
        text("text_parkour_cp", "<aqua>Kontrollpunkt", mm);
        text("text_parkour_end", "<gradient:#FFE14D:#FF6BD5><bold>Ziel</bold></gradient>", mm);
        for (int[] m : lobbyOf(decoLobby).marker("item_shop")) item(m, Material.EMERALD);
        for (int[] m : lobbyOf(decoLobby).marker("item_altar")) item(m, Material.AMETHYST_SHARD);
    }

    private void text(String marker, String miniMessage, MiniMessage mm) {
        for (int[] m : lobbyOf(decoLobby).marker(marker)) {
            Location l = new Location(world, baseX(decoLobby) + m[0] + 0.5, LOBBY_Y + m[1] + 0.2, baseZ(decoLobby) + m[2] + 0.5);
            world.spawn(l, TextDisplay.class, t -> {
                t.text(mm.deserialize(miniMessage));
                t.setBillboard(Display.Billboard.CENTER);
                t.setShadowed(true);
                t.setDefaultBackground(false);
                t.setBackgroundColor(org.bukkit.Color.fromARGB(90, 10, 10, 20));
                t.addScoreboardTag(DECO_TAG);
                t.setPersistent(false);
            });
        }
    }

    private void item(int[] m, Material mat) {
        Location l = new Location(world, baseX(decoLobby) + m[0] + 0.5, LOBBY_Y + m[1] + 0.5, baseZ(decoLobby) + m[2] + 0.5);
        world.spawn(l, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(mat));
            d.setBillboard(Display.Billboard.VERTICAL);
            d.setGlowing(false);
            d.addScoreboardTag(DECO_TAG);
            d.setPersistent(false);
        });
    }

    // ------------------------------------------------------------------ Arenen

    @Override public List<ArenaInfo> arenas() { return List.copyOf(types.values()); }

    @Override public @Nullable ArenaInfo byId(String id) { if (id == null) return null; ArenaType t = types.get(id.toLowerCase()); return t != null ? t : specials.get(id.toLowerCase()); }

    @Override public List<ArenaInfo> specials() { return List.copyOf(specials.values()); }

    @Override
    public ArenaInfo nextInRotation() {
        if (bag.isEmpty()) {
            List<ArenaType> all = new ArrayList<>(types.values());
            Collections.shuffle(all);
            // nie zweimal hintereinander – auch nicht über die Grenze des Beutels hinweg
            if (all.size() > 1 && all.get(0) == lastRotation) Collections.swap(all, 0, all.size() - 1);
            bag.addAll(all);
        }
        lastRotation = bag.poll();
        return lastRotation;
    }

    @Override
    public boolean forceNext(String id) {
        ArenaType t = id == null ? null : types.get(id.toLowerCase());
        if (t == null) return false;
        bag.remove(t);
        bag.addFirst(t);
        return true;
    }

    @Override
    public void prepare(int slot, ArenaInfo arena, Consumer<ArenaInstance> onReady) {
        if (slot < 0 || slot > 3) throw new IllegalArgumentException("Slot 0..3: " + slot);
        ArenaType type = arena instanceof ArenaType at ? at : (ArenaType) byId(arena.id());
        if (type == null) throw new IllegalArgumentException("Unbekannte Arena: " + arena.id());
        SlotInstance old = instances[slot];
        if (old != null) old.dispose();
        instances[slot] = null;
        built(type).whenComplete((b, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) {
                plugin.getLogger().log(Level.SEVERE, "Arena " + type.id() + " konnte nicht berechnet werden", err);
                return;
            }
            int ox = slotX(slot);
            // Entities (Items, Pfeile, Deko, Beschwörungen) im Slot entfernen
            int oy = type.design().baseY(), reach = Math.max(58, Math.max(type.design().reach(), wide[slot] ? 112 : 0));
            for (Entity e : world.getNearbyEntities(new Location(world, ox, (slotY[slot] + oy) / 2.0, 0), reach, 80 + Math.abs(slotY[slot] - oy) / 2.0, reach))
                if (!(e instanceof Player)) e.remove();
            Runnable place = () -> {
                long[] previous = slotKeys[slot] != null ? slotKeys[slot] : loadKeys("slot" + slot);
            if (slotY[slot] != oy) {   // andere Höhe: alte Arena dort komplett abräumen
                if (previous != null && previous.length > 0) placer.submit(new BlockPlacer.Job(world, ox, slotY[slot], 0, previous, null, () -> {}));
                previous = null;
            }
            if (type.id().equals("kippstadt") && !swept[slot]) { swept[slot] = true; previous = leftovers(ox, oy, previous); }
            placer.submit(new BlockPlacer.Job(world, ox, oy, 0, previous, b, () -> {
                slotKeys[slot] = b.keys;
                slotY[slot] = oy;
                saveKeys("slot" + slot, b.keys);
                saveSlotY(slot);
                if (wide[slot] && !type.special()) releaseWide(slot);
                SlotInstance inst = new SlotInstance(plugin, type, b, slot, world, ox, oy, 0);
                instances[slot] = inst;
                onReady.accept(inst);
            }));
            };
            if (type.special()) loadWide(slot, type.design().reach(), type.id().equals("himmelswal") || de.marc.arena.arena.spezial.Film.exists(type.id()), place); else place.run();
        }));
    }

    /** Slots, über denen schon nach Resten gesucht wurde. */
    private final boolean[] swept = new boolean[4];

    /** Reste normaler Arenen (z. B. nach einem Absturz beim Bauen) über dem Platz bis zur oberen Stadt; sonst hängen sie im Bild oder liegen im Weg. */
    private long[] leftovers(int ox, int oy, long[] known) {
        java.util.stream.LongStream.Builder out = java.util.stream.LongStream.builder();
        if (known != null) for (long k : known) out.add(k);
        for (int cx = (ox - 72) >> 4; cx <= (ox + 72) >> 4; cx++)
            for (int cz = -72 >> 4; cz <= 72 >> 4; cz++) {
                if (!world.isChunkLoaded(cx, cz)) continue;
                org.bukkit.ChunkSnapshot c = world.getChunkAt(cx, cz).getChunkSnapshot(false, false, false);
                for (int sec = (oy + 16) >> 4; sec <= (oy + 200) >> 4; sec++) {
                    if (c.isSectionEmpty(sec - (world.getMinHeight() >> 4))) continue;
                    for (int y = sec << 4; y < (sec + 1) << 4; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
                        if (!c.getBlockType(x, y, z).isAir()) out.add(de.marc.arena.arena.build.Canvas.key((cx << 4) + x - ox, y - oy, (cz << 4) + z));
                }
            }
        return out.build().toArray();
    }

    @Override public @Nullable ArenaInstance instance(int slot) { return slot < 0 || slot > 3 ? null : instances[slot]; }

    @Override
    public @Nullable ArenaInstance instanceAt(Location l) {
        for (SlotInstance s : instances) if (s != null && s.contains(l)) return s;
        return null;
    }

    @Override
    public void shutdown() {
        for (SlotInstance s : instances) if (s != null) s.dispose();
        if (lobbyTask != null) lobbyTask.cancel();
        placer.stop();
        if (world != null) {
            for (Entity e : world.getEntities()) if (e.getScoreboardTags().contains(DECO_TAG)) e.remove();
            world.removePluginChunkTickets(plugin);
        }
    }

    // ------------------------------------------------------------------ Gespeicherte Positionen

    private File keyFile(String name) {
        File dir = new File(plugin.getDataFolder(), "arena-bloecke");
        if (!dir.isDirectory() && !dir.mkdirs()) plugin.getLogger().warning("Ordner nicht anlegbar: " + dir);
        return new File(dir, name + ".bin");
    }

    private int loadLobbyY() {
        File f = keyFile("lobby-hoehe");
        if (!f.isFile()) return OLD_LOBBY_Y;
        try { return Integer.parseInt(java.nio.file.Files.readString(f.toPath()).trim()); }
        catch (Exception e) { return OLD_LOBBY_Y; }
    }

    private int loadSlotY(int slot) {
        try { return Integer.parseInt(java.nio.file.Files.readString(keyFile("slot" + slot + "-hoehe").toPath()).trim()); }
        catch (Exception e) { return ARENA_Y; }
    }

    private void saveSlotY(int slot) {
        try { java.nio.file.Files.writeString(keyFile("slot" + slot + "-hoehe").toPath(), String.valueOf(slotY[slot])); }
        catch (IOException e) { plugin.getLogger().warning("Slot-Höhe nicht speicherbar: " + e); }
    }

    /** Der Wal taucht im Intro auf einer eigenen leeren Bühne auf. */
    public static final int STAGE_Z = 320;

    /** Größeren Bereich für eine Special-Arena laden (im Hintergrund), danach bauen. */
    private void loadWide(int slot, int r, boolean stage, Runnable then) {
        wide[slot] = true;
        List<CompletableFuture<?>> all = new ArrayList<>();
        int cx = slotX(slot);
        for (int x = (cx - r) >> 4; x <= (cx + r) >> 4; x++)
            for (int z = -r >> 4; z <= (stage ? STAGE_Z + r : r) >> 4; z++) all.add(world.getChunkAtAsync(x, z).thenAccept(c -> c.addPluginChunkTicket(plugin)));
        CompletableFuture.allOf(all.toArray(new CompletableFuture[0])).whenComplete((v, e) -> Bukkit.getScheduler().runTask(plugin, then));
    }

    private void releaseWide(int slot) {
        wide[slot] = false;
        int cx = slotX(slot);
        for (int x = (cx - 112) >> 4; x <= (cx + 112) >> 4; x++)
            for (int z = -112 >> 4; z <= (STAGE_Z + 112) >> 4; z++)
                if (x < (cx - 58) >> 4 || x > (cx + 58) >> 4 || z < -58 >> 4 || z > 58 >> 4) world.removePluginChunkTicket(x, z, plugin);
    }

    private void saveLobbyY() {
        try { java.nio.file.Files.writeString(keyFile("lobby-hoehe").toPath(), String.valueOf(LOBBY_Y)); }
        catch (IOException e) { plugin.getLogger().warning("Lobby-Höhe nicht speicherbar: " + e); }
    }

    /** Vorschau-Bau eines Plans an fester Stelle (nicht Teil des Spiels, z. B. die Neon-Stadt). */
    public void placePreview(de.marc.arena.arena.build.ArenaDesign design, int ox, int oy, int oz, java.util.function.Consumer<BuiltArena> done) {
        long[] old = loadKeys("preview_" + design.id());
        CompletableFuture.supplyAsync(design::create).whenComplete((b, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) { plugin.getLogger().log(Level.SEVERE, "Vorschau " + design.id() + " fehlgeschlagen", err); return; }
            placer.submit(new BlockPlacer.Job(world, ox, oy, oz, old, b, () -> {
                saveKeys("preview_" + design.id(), b.keys);
                done.accept(b);
            }));
        }));
    }

    private long[] loadKeys(String name) {
        File f = keyFile(name);
        if (!f.isFile()) return null;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(f)))) {
            int n = in.readInt();
            long[] k = new long[n];
            for (int i = 0; i < n; i++) k[i] = in.readLong();
            return k;
        } catch (IOException e) {
            plugin.getLogger().warning("Konnte " + f + " nicht lesen: " + e);
            return null;
        }
    }

    private void saveKeys(String name, long[] keys) {
        File f = keyFile(name);
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(f)))) {
            out.writeInt(keys.length);
            for (long k : keys) out.writeLong(k);
        } catch (IOException e) {
            plugin.getLogger().warning("Konnte " + f + " nicht schreiben: " + e);
        }
    }
}
