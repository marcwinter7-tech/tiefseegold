package de.marc.arena.game.pack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

/**
 * Auslieferung des eingebetteten Resource Packs (docs/PACK-CONTRACT.md Abschnitt 5).
 * Das Pack geht nur an Spieler in der Arena-Welt (Lobby + Matches) und wird beim Verlassen wieder entfernt,
 * damit andere Spielmodi auf demselben Server unverändert bleiben.
 */
public final class PackService implements Listener {

    /** Feste Pack-UUID – damit kann genau dieses Pack wieder entfernt werden. */
    public static final UUID PACK_ID = UUID.nameUUIDFromBytes("mutationsarena:resourcepack".getBytes(StandardCharsets.UTF_8));

    private static PackService instance;

    private final JavaPlugin plugin;
    private final Glyphs glyphs;
    private GameManager manager;

    private final boolean enabled;
    private final String mode;
    private final int port;
    private final String host;
    private final String configuredUrl;
    private final boolean required;
    private final String prompt;
    private final String declinedHint;

    private byte[] zip;
    private String sha1Hex;
    private String url;
    private HttpServer server;
    private ExecutorService executor;

    private final Map<UUID, Status> status = new HashMap<>();
    private final Set<UUID> sent = new HashSet<>();
    private final Set<UUID> hinted = new HashSet<>();

    public PackService(JavaPlugin plugin) {
        this.plugin = plugin;
        FileConfiguration c = plugin.getConfig();
        this.enabled = c.getBoolean("resourcepack.enabled", true);
        this.mode = c.getString("resourcepack.mode", "self-host").trim().toLowerCase();
        this.port = c.getInt("resourcepack.port", 8165);
        this.host = c.getString("resourcepack.host", "").trim();
        this.configuredUrl = c.getString("resourcepack.url", "").trim();
        this.required = c.getBoolean("resourcepack.required", false);
        this.prompt = c.getString("resourcepack.hinweis",
                "<gold>MutationsArena</gold> <gray>nutzt ein eigenes Resource Pack (Menüs, HUD, Sounds). Nur in der Arena aktiv.");
        this.declinedHint = c.getString("resourcepack.abgelehnt",
                "<gray>Ohne Resource Pack siehst du die einfache Optik. Mit <yellow>/arena pack</yellow> kannst du es jederzeit laden.");
        this.glyphs = Glyphs.load(plugin.getResource("pack-glyphs.json"), plugin.getLogger());
        instance = this;
    }

    public static PackService get() { return instance; }

    /** Glyphen-Tabelle (leer, wenn nicht vorhanden). */
    public static Glyphs glyphs() { return instance == null ? Glyphs.empty() : instance.glyphs; }

    /** Hat der Spieler das Pack geladen (und ist die neue Optik verfügbar)? */
    public static boolean active(Player p) {
        PackService s = instance;
        return s != null && p != null && s.enabled && s.glyphs.loaded()
                && s.sent.contains(p.getUniqueId()) && s.status.get(p.getUniqueId()) == Status.SUCCESSFULLY_LOADED;
    }

    /** Spielt einen Pack-Sound (mutationsarena:key) – nur für Spieler mit Pack. */
    public static boolean sound(Player p, String key, float volume, float pitch) {
        if (!active(p)) return false;
        p.playSound(p.getLocation(), "mutationsarena:" + key, SoundCategory.MASTER, volume, pitch);
        return true;
    }

    public void bind(GameManager manager) { this.manager = manager; }

    // ------------------------------------------------------------------ Start / Stopp

    public void start() {
        if (!enabled) {
            plugin.getLogger().info("Resource Pack ist deaktiviert (resourcepack.enabled: false).");
            return;
        }
        zip = readZip();
        if (zip == null) {
            plugin.getLogger().warning("resourcepack.zip fehlt in der Jar – es wird kein Pack verschickt (alte Optik).");
            return;
        }
        try {
            sha1Hex = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(zip));
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "SHA-1 konnte nicht berechnet werden", e);
            return;
        }
        if (!glyphs.loaded()) plugin.getLogger().warning("pack-glyphs.json fehlt oder ist leer – Pack wird verschickt, Menüs bleiben in der alten Optik.");
        if (mode.equals("url")) {
            if (configuredUrl.isEmpty()) {
                plugin.getLogger().warning("resourcepack.mode ist 'url', aber resourcepack.url ist leer – kein Pack.");
                return;
            }
            url = configuredUrl;
        } else {
            startServer();
        }
        if (url != null) plugin.getLogger().info("Resource Pack: " + url + " (SHA-1 " + sha1Hex + ", " + (zip.length / 1024) + " KB, "
                + glyphs.glyphCount() + " Glyphen)");
    }

    private byte[] readZip() {
        try (InputStream in = plugin.getResource("resourcepack.zip")) {
            if (in == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            in.transferTo(out);
            byte[] b = out.toByteArray();
            if (b.length == 0) return null;
            // Prüfen, ob die Zip heil ist (z. B. nicht vom Maven-Resource-Filtering verändert)
            int entries = 0;
            try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(b))) {
                java.util.zip.ZipEntry e;
                while ((e = z.getNextEntry()) != null) { z.transferTo(java.io.OutputStream.nullOutputStream()); entries++; }
            } catch (Exception ex) {
                plugin.getLogger().severe("resourcepack.zip in der Jar ist beschädigt (" + ex.getMessage() + ") – kein Pack. "
                        + "Tipp: Zip-Dateien dürfen beim Build nicht gefiltert werden (pom.xml nonFilteredFileExtensions).");
                return null;
            }
            if (entries == 0) return null;
            return b;
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "resourcepack.zip konnte nicht gelesen werden", e);
            return null;
        }
    }

    private void startServer() {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 8);
            executor = Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "MutationsArena-Pack-HTTP");
                t.setDaemon(true);
                return t;
            });
            server.setExecutor(executor);
            server.createContext("/", this::handle);
            server.start();
            String h = host;
            if (h.isEmpty()) {
                String ip = Bukkit.getIp();
                h = ip == null || ip.isBlank() || ip.equals("0.0.0.0") ? "localhost" : ip;
                if (h.equals("localhost")) plugin.getLogger().warning("resourcepack.host ist leer – nutze 'localhost'. Das klappt nur, wenn Minecraft auf "
                        + "demselben Rechner läuft. Für andere Spieler: resourcepack.host auf die öffentliche IP/Domain setzen.");
            }
            url = "http://" + h + ":" + port + "/mutationsarena-" + sha1Hex.substring(0, 12) + ".zip";
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Pack-Webserver konnte Port " + port + " nicht öffnen – kein Pack. "
                    + "(Anderen Port in resourcepack.port wählen oder resourcepack.mode: url nutzen)", e);
            stopServer();
        }
    }

    private void handle(HttpExchange ex) throws IOException {
        try (ex) {
            String path = ex.getRequestURI().getPath();
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod()) && !"HEAD".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.sendResponseHeaders(405, -1);
                return;
            }
            if (path == null || !path.startsWith("/mutationsarena") || !path.endsWith(".zip") || zip == null) {
                ex.sendResponseHeaders(404, -1);
                return;
            }
            ex.getResponseHeaders().add("Content-Type", "application/zip");
            boolean head = "HEAD".equalsIgnoreCase(ex.getRequestMethod());
            ex.sendResponseHeaders(200, head ? -1 : zip.length);
            if (!head) try (OutputStream os = ex.getResponseBody()) { os.write(zip); }
        }
    }

    public void stop() {
        for (UUID id : new HashSet<>(sent)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) try { p.removeResourcePacks(PACK_ID); } catch (Throwable ignored) {}
        }
        sent.clear();
        stopServer();
        instance = null;
    }

    private void stopServer() {
        if (server != null) { try { server.stop(0); } catch (Throwable ignored) {} server = null; }
        if (executor != null) { executor.shutdownNow(); executor = null; }
    }

    // ------------------------------------------------------------------ Senden / Entfernen

    public boolean available() { return enabled && url != null && sha1Hex != null; }

    /** Schickt das Pack, falls der Spieler es noch nicht hat. */
    public void ensure(Player p) {
        if (p == null || !available()) return;
        if (sent.contains(p.getUniqueId())) {
            Status s = status.get(p.getUniqueId());
            if (s == Status.SUCCESSFULLY_LOADED || s == Status.ACCEPTED || s == Status.DOWNLOADED || s == Status.DECLINED || s == null) return;
        }
        send(p);
    }

    /** Schickt das Pack (erneut). */
    public void send(Player p) {
        if (p == null || !available()) return;
        try {
            ResourcePackInfo info = ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(url), sha1Hex);
            p.sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(info).replace(false)
                    .required(required).prompt(Text.mm(prompt)).build());
            sent.add(p.getUniqueId());
            status.remove(p.getUniqueId());
        } catch (Throwable t) {
            plugin.getLogger().log(Level.WARNING, "Resource Pack konnte nicht an " + p.getName() + " geschickt werden", t);
        }
    }

    /** Entfernt das Pack wieder (Verlassen der Arena). */
    public void remove(Player p) {
        if (p == null || !sent.remove(p.getUniqueId())) return;
        status.remove(p.getUniqueId());
        try { p.removeResourcePacks(PACK_ID); } catch (Throwable ignored) {}
    }

    public String statusText(Player p) {
        if (!enabled) return "deaktiviert (config)";
        if (!available()) return "nicht verfügbar (siehe Konsole)";
        if (!sent.contains(p.getUniqueId())) return "nicht geschickt";
        Status s = status.get(p.getUniqueId());
        if (s == null) return "geschickt, warte auf Antwort";
        return switch (s) {
            case SUCCESSFULLY_LOADED -> "geladen";
            case DECLINED -> "abgelehnt";
            case ACCEPTED, DOWNLOADED -> "wird geladen";
            default -> "fehlgeschlagen (" + s.name() + ")";
        };
    }

    public String url() { return url; }

    // ------------------------------------------------------------------ Ereignisse

    private boolean inArena(Player p) { return manager != null && manager.inArenaWorld(p); }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent e) {
        if (!PACK_ID.equals(e.getID())) return;
        Player p = e.getPlayer();
        Status s = e.getStatus();
        status.put(p.getUniqueId(), s);
        switch (s) {
            case DECLINED -> {
                if (hinted.add(p.getUniqueId())) p.sendMessage(Text.msg(declinedHint));
            }
            case FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> {
                p.sendMessage(Text.msg("<red>Das Resource Pack konnte nicht geladen werden <gray>(" + s.name() + ")<red>. "
                        + "<gray>Es geht mit der einfachen Optik weiter. Neuer Versuch: <yellow>/arena pack"));
                plugin.getLogger().warning("Resource Pack bei " + p.getName() + ": " + s + " (URL " + url + ")");
            }
            case SUCCESSFULLY_LOADED -> {
                if (!inArena(p)) {
                    // inzwischen schon wieder draußen
                    Bukkit.getScheduler().runTask(plugin, () -> { if (!inArena(p)) remove(p); });
                }
            }
            default -> {}
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (p.isOnline() && inArena(p)) ensure(p); }, 20L);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (inArena(p)) ensure(p);
        else if (manager != null && manager.world() != null && manager.world().equals(e.getFrom())) remove(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        sent.remove(id);
        status.remove(id);
        hinted.remove(id);
    }
}
