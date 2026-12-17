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

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Keys.init(this);
        GameConfig config = new GameConfig(getConfig());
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
