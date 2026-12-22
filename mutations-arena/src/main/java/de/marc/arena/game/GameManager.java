package de.marc.arena.game;

import de.marc.arena.api.ArenaMode;
import de.marc.arena.api.ArenaService;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.game.combat.DamagePipeline;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.PlayerStates;
import de.marc.arena.game.shop.ShopCatalog;
import de.marc.arena.game.stats.HallOfFame;
import de.marc.arena.game.ui.LobbyItems;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Zentrale: hält das laufende Match und die Dienste, startet/stoppt Matches. */
public final class GameManager {

    private final JavaPlugin plugin;
    private final GameConfig config;
    private final ArenaService arenas;
    private final MutationRegistry registry;
    private final ShopCatalog catalog;
    private final HallOfFame hallOfFame;
    private final PlayerSnapshots snapshots;
    private final DamagePipeline pipeline;
    private final Map<UUID, Integer> teamSelection = new HashMap<>();
    private final AdminSettings admin = new AdminSettings();
    private final de.marc.arena.game.stats.MutationCollection collection;
    private de.marc.arena.game.ui.Museum museum;
    private Match match;
    private boolean worldReady;

    public GameManager(JavaPlugin plugin, GameConfig config, ArenaService arenas, MutationRegistry registry) {
        this.plugin = plugin;
        this.config = config;
        this.arenas = arenas;
        this.registry = registry;
        de.marc.arena.game.util.Chat.quietInMatch = !config.matchChat;
        de.marc.arena.game.util.Chat.inMatch = p -> match != null && match.player(p) != null;
        this.catalog = new ShopCatalog(config.priceOverrides, config.rerollTokenPrice);
        this.hallOfFame = new HallOfFame(plugin);
        de.marc.arena.game.cosmetic.CosmeticService cos = new de.marc.arena.game.cosmetic.CosmeticService(plugin, hallOfFame);
        cos.inLobby = p -> {
            if (!worldReady || !inArenaWorld(p)) return false;
            if (match != null && match.isFighting(p)) return false;
            org.bukkit.Location spawn = arenas.lobbySpawn();
            return spawn != null && spawn.getWorld() == p.getWorld() && spawn.distanceSquared(p.getLocation()) < 90 * 90;
        };
        this.collection = new de.marc.arena.game.stats.MutationCollection(plugin);
        this.snapshots = new PlayerSnapshots(plugin);
        this.pipeline = new DamagePipeline(this);
    }

    public JavaPlugin plugin() { return plugin; }
    public GameConfig config() { return config; }
    public ArenaService arenas() { return arenas; }
    public MutationRegistry registry() { return registry; }
    public ShopCatalog catalog() { return catalog; }
    public HallOfFame hallOfFame() { return hallOfFame; }
    public de.marc.arena.game.stats.MutationCollection collection() { return collection; }
    public de.marc.arena.game.ui.Museum museum() { return museum; }
    public void museum(de.marc.arena.game.ui.Museum m) { this.museum = m; }
    public PlayerSnapshots snapshots() { return snapshots; }
    public DamagePipeline pipeline() { return pipeline; }
    public Map<UUID, Integer> teamSelection() { return teamSelection; }
    public Match match() { return match; }
    public AdminSettings admin() { return admin; }

    /** Sorgt für ein Match, in dem Admin-Werkzeuge greifen (startet sonst den Testmodus). */
    public Match ensureMatchOrSandbox(CommandSender sender) {
        if (match != null) return match;
        if (!worldReady) { sender.sendMessage(Text.msg("<red>Die Arena-Welt wird noch vorbereitet …")); return null; }
        match = Match.sandbox(this);
        match.start();
        sender.sendMessage(Text.msg("<yellow>Kein Match aktiv – <white>Testmodus</white> gestartet. <gray>(/arena stop beendet ihn)"));
        return match;
    }

    /** /arena solo [2v2|ffa|team] – kompletter Ablauf gegen Trainingsgegner. */
    public boolean startSolo(Player sender, ArenaMode mode, boolean withEveryone) {
        if (!worldReady) { sender.sendMessage(Text.msg("<red>Die Arena-Welt wird noch vorbereitet …")); return false; }
        if (match != null && !match.isSandbox()) { sender.sendMessage(Text.msg("<red>Es läuft bereits ein Match. <gray>(/arena stop)")); return false; }
        if (match != null) match.stop("Testmodus beendet – Solo-Training startet.");
        List<Player> humans = new ArrayList<>();
        humans.add(sender);
        if (withEveryone) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p != sender && humans.size() < (mode == ArenaMode.DUO ? 4 : 2)) humans.add(p);
        }
        for (Player p : humans) snapshots.saveIfAbsent(p);
        match = Match.createSolo(this, mode, humans);
        match.start();
        match.broadcast("<aqua>Solo-Training</aqua> <gray>gegen Trainingsgegner. Admin-Werkzeuge: <white>/arena admin");
        return true;
    }
    public boolean worldReady() { return worldReady; }
    public void setWorldReady(boolean ready) { this.worldReady = ready; }

    public World world() {
        if (!worldReady) return null;
        try { return arenas.world(); } catch (Exception e) { return null; }
    }

    public boolean inArenaWorld(Entity e) { return e != null && inArenaWorld(e.getLocation()); }

    public boolean inArenaWorld(Location loc) {
        World w = world();
        return w != null && loc != null && w.equals(loc.getWorld());
    }

    public boolean inLobby(Location loc) {
        if (!inArenaWorld(loc)) return false;
        try { return arenas.isInLobby(loc); } catch (Exception e) { return false; }
    }

    // ------------------------------------------------------------------ Match

    public boolean startMatch(CommandSender sender, ArenaMode mode) {
        if (!worldReady) { sender.sendMessage(Text.msg("<red>Die Arena-Welt wird noch vorbereitet …")); return false; }
        if (match != null && !match.isSandbox()) { sender.sendMessage(Text.msg("<red>Es läuft bereits ein Match. <gray>(/arena stop)")); return false; }
        if (match != null) match.stop("Testmodus beendet – ein Match startet.");
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.size() < 2) { sender.sendMessage(Text.msg("<red>Mindestens 2 Spieler nötig.")); return false; }
        List<List<Player>> teams = new ArrayList<>();
        if (mode == ArenaMode.FFA) {
            if (online.size() > 4) {
                sender.sendMessage(Text.msg("<red>Jeder gegen jeden geht mit höchstens 4 Spielern."));
                return false;
            }
            Collections.shuffle(online);
            for (Player p : online) teams.add(new ArrayList<>(List.of(p)));
        } else {
            List<Player> red = new ArrayList<>(), blue = new ArrayList<>(), rest = new ArrayList<>();
            for (Player p : online) {
                Integer t = teamSelection.get(p.getUniqueId());
                if (t == null) rest.add(p); else (t == 0 ? red : blue).add(p);
            }
            Collections.shuffle(rest);
            for (Player p : rest) (red.size() <= blue.size() ? red : blue).add(p);
            if (red.isEmpty()) red.add(blue.remove(blue.size() - 1));
            if (blue.isEmpty()) blue.add(red.remove(red.size() - 1));
            teams.add(red);
            teams.add(blue);
            if (red.size() != blue.size()) sender.sendMessage(Text.msg("<yellow>Hinweis: Die Teams sind ungleich groß."));
        }
        for (Player p : online) snapshots.saveIfAbsent(p);
        match = Match.create(this, mode, teams);
        match.start();
        return true;
    }

    public void stopMatch(CommandSender sender) {
        if (match == null) { sender.sendMessage(Text.msg("<gray>Es läuft kein Match.")); return; }
        match.stop("Das Match wurde von " + sender.getName() + " abgebrochen.");
        // offene Draft-/Shop-Fenster würden sonst ohne Match stehen bleiben
        for (Player p : Bukkit.getOnlinePlayers())
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof de.marc.arena.game.ui.Menu) p.closeInventory();
    }

    /** Vom Match aufgerufen, wenn es vorbei/abgebrochen ist. */
    public void onMatchFinished(Match finished) {
        if (match == finished) match = null;
        if (finished == null || finished.isSandbox() || !(arenas instanceof de.marc.arena.arena.ArenaManager am) || am.citadel() == null) return;
        int every = Math.max(1, plugin.getConfig().getInt("lobby.wechsel-alle-matches", 3));
        java.io.File f = new java.io.File(plugin.getDataFolder(), "arena-bloecke/lobby-matches.txt");
        int n = 0;
        try { n = Integer.parseInt(java.nio.file.Files.readString(f.toPath()).trim()); } catch (Exception ignored) {}
        n++;
        boolean sw = n >= every;
        if (sw) n = 0;
        try { java.nio.file.Files.writeString(f.toPath(), String.valueOf(n)); } catch (Exception ignored) {}
        if (!sw) {
            int left = every - n;
            for (Player p : Bukkit.getOnlinePlayers()) if (inLobby(p.getLocation()))
                p.sendMessage(Text.msg("<gray>Lobby-Wechsel in <white>" + left + "</white> Match" + (left == 1 ? "" : "es") + "."));
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (match == null) switchLobbyNow(); }, 60L);
    }

    /** Lobby sofort wechseln (auch per /arena lobbywechsel). */
    public void switchLobbyNow() {
        if (!(arenas instanceof de.marc.arena.arena.ArenaManager am) || am.citadel() == null) return;
        int every = Math.max(1, plugin.getConfig().getInt("lobby.wechsel-alle-matches", 3));
        {
            am.switchLobby();
            Location spawn = am.lobbySpawn();
            boolean citadel = am.activeLobby() == 1;
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!inLobby(p.getLocation())) continue;
                p.teleport(spawn);
                am.applyLobbyAmbience(p);
                p.showTitle(net.kyori.adventure.title.Title.title(
                        Text.mm(citadel ? "<gradient:#FFE14D:#FF6A00:#C21807><bold>DRACHENZITADELLE</bold></gradient>" : "<gradient:#C58BFF:#4DFFF3><bold>STERNWARTE</bold></gradient>"),
                        Text.mm("<gray>Neue Lobby für die nächsten " + every + " Matches")));
                p.playSound(p.getLocation(), citadel ? org.bukkit.Sound.ENTITY_ENDER_DRAGON_GROWL : org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1f);
            }
        }
    }

    /** /arena give – auch ohne Match (startet dann den Testmodus). */
    public void giveMutation(CommandSender sender, Player target, String id) {
        Mutation proto = registry.prototype(id);
        if (proto == null) { sender.sendMessage(Text.msg("<red>Unbekannte Mutation: " + id)); return; }
        if (match == null) {
            if (!worldReady) { sender.sendMessage(Text.msg("<red>Die Arena-Welt wird noch vorbereitet …")); return; }
            match = Match.sandbox(this);
            match.start();
            sender.sendMessage(Text.msg("<yellow>Kein Match aktiv – <white>Testmodus</white> gestartet. Fähigkeiten und Hooks funktionieren überall außerhalb der Lobby. <gray>(/arena stop)"));
        }
        ArenaPlayer ap = match.player(target);
        if (ap == null) {
            if (!match.isSandbox()) { sender.sendMessage(Text.msg("<red>" + target.getName() + " spielt nicht im Match mit.")); return; }
            ap = match.addSandboxPlayer(target);
        }
        if (ap.hasMutation(id)) { sender.sendMessage(Text.msg("<red>" + target.getName() + " hat " + proto.name() + " schon.")); return; }
        Mutation m = match.acquireMutation(ap, id);
        if (m == null) { sender.sendMessage(Text.msg("<red>Mutation konnte nicht erzeugt werden (siehe Konsole).")); return; }
        String c = Text.color(m.rarity());
        sender.sendMessage(Text.msg("<green>" + target.getName() + " hat " + c + m.name() + " <green>erhalten."));
        if (sender != target) target.sendMessage(Text.msg("Du hast " + c + m.name() + " <gray>erhalten."));
    }

    /** Holt einen Spieler in die Lobby (mit Sicherung seines bisherigen Zustands). */
    public void bringToLobby(Player p) {
        if (!worldReady) return;
        if (!inArenaWorld(p)) snapshots.saveIfAbsent(p);
        if (match != null && match.player(p) != null) return;
        PlayerStates.lobby(p, arenas, true);
        LobbyItems.giveIdle(p);
    }

    /** /arena verlassen: Sicherung wiederherstellen. */
    public void leave(Player p) {
        if (match != null && !match.isSandbox() && match.player(p) != null) {
            p.sendMessage(Text.msg("<red>Du spielst gerade im Match mit."));
            return;
        }
        if (match != null && match.isSandbox() && match.player(p) != null) {
            p.sendMessage(Text.msg("<gray>Testmodus: nutze /arena stop, um ihn zu beenden."));
        }
        if (snapshots.restore(p)) p.sendMessage(Text.msg("<green>Willkommen zurück – Inventar und Ort wiederhergestellt."));
        else p.sendMessage(Text.msg("<gray>Keine Sicherung vorhanden."));
    }

    public void shutdown() {
        if (match != null) match.stop("Das Plugin wird beendet – Match abgebrochen.");
        match = null;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (inArenaWorld(p) && snapshots.has(p)) snapshots.restore(p);
        }
        hallOfFame.save();
        if (de.marc.arena.game.cosmetic.CosmeticService.get() != null) de.marc.arena.game.cosmetic.CosmeticService.get().shutdown();
    }
}
