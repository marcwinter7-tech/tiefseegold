package de.marc.arena.game;

import de.marc.arena.api.MutationRegistry;
import de.marc.arena.arena.ArenaManager;
import de.marc.arena.game.command.ArenaCommand;
import de.marc.arena.game.command.PlayerCommands;
import de.marc.arena.game.listener.CombatListener;
import de.marc.arena.game.listener.PlayerListener;
import de.marc.arena.game.listener.ProtectionListener;
import de.marc.arena.game.ui.MenuListener;
import de.marc.arena.mutation.MutationCatalog;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/** Hauptklasse von MutationsArena. */
public final class MutationsArenaPlugin extends JavaPlugin {

    private GameManager manager;
    private ArenaManager arenas;
    private de.marc.arena.game.pack.PackService pack;
    private de.marc.arena.game.ui.LobbyCosmos cosmos;
    private de.marc.arena.game.ui.ParkourService parkour;
    private de.marc.arena.game.ui.EmoteService emotes;
    private de.marc.arena.game.stats.TrophyService trophies;
    private static de.marc.arena.game.ui.LeaderboardBoard board;
    private static de.marc.arena.game.ui.LobbyExtras extras;

    /** Haustiere & Lobby-Musik. */
    public static de.marc.arena.game.ui.LobbyExtras extras() { return extras; }

    private static MutationsArenaPlugin self;

    /** Nach einem Lobby-Wechsel: Trophäen, Tafel, Museum und Parkour in der neuen Lobby aufbauen. */
    public static void refreshLobbyServices() {
        if (self == null) return;
        try { if (self.trophies != null) self.trophies.spawn(); } catch (Throwable t) { self.getLogger().warning("Trophäen: " + t); }
        try { if (board != null) board.start(); } catch (Throwable t) { self.getLogger().warning("Tafel: " + t); }
        try { if (self.manager.museum() != null) self.manager.museum().spawn(); } catch (Throwable t) { self.getLogger().warning("Museum: " + t); }
        try { if (self.parkour != null) self.parkour.start(); } catch (Throwable t) { self.getLogger().warning("Parkour: " + t); }
    }

    /** Ranglistentafel (nach Matchende neu zeichnen). */
    public static de.marc.arena.game.ui.LeaderboardBoard board() { return board; }

    /** Ältere config.yml: neue Gold-Standardwerte übernehmen, alle anderen Einstellungen (z. B. Resource-Pack-Link) bleiben. */
    private void migrateConfig() {
        var c = getConfig();
        int v = c.getInt("config-version", 1);
        if (v >= 5) return;
        var d = c.getDefaults();
        if (d == null) return;
        if (v < 3) {
            for (String k : new String[]{"gold.start", "gold.grundeinkommen", "gold.grundeinkommen-pro-runde", "gold.sieg", "gold.kill", "gold.assist"})
                c.set(k, d.get(k));
            if (!c.isSet("zeiten.auf-bereit-warten")) c.set("zeiten.auf-bereit-warten", true);
        }
        // Version 4: normales Kampfsystem (Schlag-Cooldown), 15 Herzen, −35 % Schaden
        if (v < 4) for (String k : new String[]{"kampf.angriffs-tempo", "kampf.herzen", "kampf.schaden-faktor"}) c.set(k, d.get(k));
        // Version 5: mehr Runden (Team doppelt, Jeder gegen jeden +25 %)
        for (String k : new String[]{"leben.start-team", "leben.start-ffa", "leben.anstieg-team", "leben.anstieg-ffa"}) c.set(k, d.get(k));
        c.set("config-version", 5);
        saveConfig();
        getLogger().info("config.yml auf Version 5 aktualisiert (Kampfsystem, Herzen, Schaden, Rundenzahl).");
    }

    @Override
    public void onEnable() {
        self = this;
        saveDefaultConfig();
        migrateConfig();
        Keys.init(this);
        GameConfig config = new GameConfig(getConfig());
        de.marc.arena.game.combat.StatApplier.bonusHealth = config.bonusHealth;
        pack = new de.marc.arena.game.pack.PackService(this);

        MutationRegistry registry = new MutationRegistry();
        try {
            MutationCatalog.registerAll(registry);
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "Mutationen konnten nicht vollständig registriert werden", t);
        }
        getLogger().info(registry.size() + " Mutationen registriert.");

        arenas = new ArenaManager(this);
        manager = new GameManager(this, config, arenas, registry);

        PluginManager pm = getServer().getPluginManager();
        pack.bind(manager);
        de.marc.arena.game.ui.EventScreens.install(manager);
        pm.registerEvents(pack, this);
        try {
            pack.start();
        } catch (Throwable t) {
            getLogger().log(Level.WARNING, "Resource Pack konnte nicht vorbereitet werden", t);
        }
        PlayerListener players = new PlayerListener(manager);
        pm.registerEvents(new MenuListener(this), this);
        pm.registerEvents(manager.pipeline(), this);
        pm.registerEvents(players, this);
        pm.registerEvents(new CombatListener(manager), this);
        pm.registerEvents(new ProtectionListener(manager), this);

        emotes = new de.marc.arena.game.ui.EmoteService(manager);
        pm.registerEvents(emotes, this);
        emotes.start();
        register("emote", new org.bukkit.command.TabExecutor() {
            @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                org.bukkit.entity.Player target = sender instanceof org.bukkit.entity.Player p ? p : null;
                if (args.length >= 2 && sender.hasPermission("arena.admin")) target = getServer().getPlayerExact(args[1]);
                if (target == null) return true;
                if (args.length == 0) { emotes.openMenu(target); return true; }
                var e = de.marc.arena.game.ui.EmoteService.Emote.byId(args[0]);
                if (e == null) { sender.sendMessage(de.marc.arena.game.util.Text.msg("<red>Unbekanntes Emote. <gray>67, twerk, fisch, lachen, huhn")); return true; }
                emotes.play(target, e);
                return true;
            }
            @Override public java.util.List<String> onTabComplete(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                java.util.List<String> out = new java.util.ArrayList<>();
                if (args.length == 1) for (var e : de.marc.arena.game.ui.EmoteService.Emote.values()) out.add(e.id);
                return out;
            }
        });

        extras = new de.marc.arena.game.ui.LobbyExtras(manager);
        pm.registerEvents(extras, this);
        extras.start();
        org.bukkit.command.TabExecutor extrasCmd = new org.bukkit.command.TabExecutor() {
            @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                org.bukkit.entity.Player p = sender instanceof org.bukkit.entity.Player pl ? pl : null;
                if (args.length >= 2 && sender.hasPermission("arena.admin")) p = getServer().getPlayerExact(args[1]);
                if (p == null) return true;
                if (args.length == 0) { extras.open(p); return true; }
                if (!extras.command(p, command.getName().equalsIgnoreCase("musik"), args[0])) sender.sendMessage(de.marc.arena.game.util.Text.msg("<red>Unbekannt oder gesperrt."));
                return true;
            }
            @Override public java.util.List<String> onTabComplete(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                return java.util.List.of();
            }
        };
        register("haustier", extrasCmd);
        register("musik", extrasCmd);
        register("arenawahl", new org.bukkit.command.TabExecutor() {
            @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                if (!(sender instanceof org.bukkit.entity.Player p)) return true;
                var m = manager.match();
                if (m == null || !m.canVote(m.player(p))) { p.sendMessage(de.marc.arena.game.util.Text.msg("<gray>Du darfst gerade keine Arena wählen.")); return true; }
                new de.marc.arena.game.ui.ArenaVoteMenu(p, m).open();
                return true;
            }
            @Override public java.util.List<String> onTabComplete(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                return java.util.List.of();
            }
        });

        register("arena", new ArenaCommand(manager));
        PlayerCommands pc = new PlayerCommands(manager, players);
        register("shop", pc);
        register("draft", pc);
        register("stats", pc);
        register("kosmetik", new org.bukkit.command.TabExecutor() {
            @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                if (sender instanceof org.bukkit.entity.Player p) de.marc.arena.game.ui.PackCosmeticMenu.open(p);
                return true;
            }
            @Override public java.util.List<String> onTabComplete(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
                return java.util.List.of();
            }
        });

        try {
            arenas.init(() -> {
                manager.setWorldReady(true);
                World w = manager.world();
                if (w != null && w.getDifficulty() == Difficulty.PEACEFUL) w.setDifficulty(Difficulty.NORMAL);
                getLogger().info("Arena-Welt bereit (" + arenas.arenas().size() + " Arenen).");
                try { var museum = new de.marc.arena.game.ui.Museum(manager); manager.museum(museum); museum.spawn(); } catch (Throwable t) { getLogger().log(Level.WARNING, "Museum", t); }
                try { cosmos = new de.marc.arena.game.ui.LobbyCosmos(manager); cosmos.spawn(); } catch (Throwable t) { getLogger().log(Level.WARNING, "Lobby-Himmel", t); }
                try { parkour = new de.marc.arena.game.ui.ParkourService(manager); parkour.start(); } catch (Throwable t) { getLogger().log(Level.WARNING, "Sternenpfad", t); }
                try { trophies = new de.marc.arena.game.stats.TrophyService(manager); trophies.spawn(); } catch (Throwable t) { getLogger().log(Level.WARNING, "Trophäenraum", t); }
                try { new de.marc.arena.game.ui.CitadelPreview(manager).start(); } catch (Throwable t) { getLogger().log(Level.WARNING, "Drachenzitadelle", t); }
                try {
                    board = new de.marc.arena.game.ui.LeaderboardBoard(manager, parkour);
                    getServer().getPluginManager().registerEvents(board, MutationsArenaPlugin.this);
                    board.start();
                } catch (Throwable t) { getLogger().log(Level.WARNING, "Ranglistentafel", t); }
                for (Player p : getServer().getOnlinePlayers()) {
                    if (config.localJoinLobby) {
                        manager.bringToLobby(p);
                        PlayerListener.greet(p);
                    } else if (manager.inArenaWorld(p)) {
                        manager.bringToLobby(p);
                    }
                    if (manager.inArenaWorld(p)) pack.ensure(p);
                }
            });
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "Arena-Welt konnte nicht erstellt werden", t);
        }
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd == null) {
            getLogger().warning("Befehl /" + name + " fehlt in plugin.yml");
            return;
        }
        cmd.setExecutor(executor);
        cmd.setTabCompleter(executor);
    }

    @Override
    public void onDisable() {
        if (cosmos != null) cosmos.stop();
        if (parkour != null) parkour.stop();
        if (emotes != null) emotes.stop();
        if (extras != null) extras.stop();
        de.marc.arena.game.command.ArenaCommand.stopPreview();
        if (trophies != null) trophies.stop();
        if (board != null) board.stop();
        try {
            if (pack != null) pack.stop();
        } catch (Throwable t) {
            getLogger().log(Level.WARNING, "Fehler beim Beenden des Pack-Webservers", t);
        }
        try {
            if (manager != null) manager.shutdown();
        } catch (Throwable t) {
            getLogger().log(Level.WARNING, "Fehler beim Beenden des Matches", t);
        }
        try {
            if (arenas != null) arenas.shutdown();
        } catch (Throwable t) {
            getLogger().log(Level.WARNING, "Fehler beim Beenden des Arena-Dienstes", t);
        }
    }

    public GameManager manager() { return manager; }
}
