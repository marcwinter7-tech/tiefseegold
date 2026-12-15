package de.marc.arena.arena;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaInstance;
import de.marc.arena.api.ArenaService;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.function.Consumer;

// STUB nur fürs isolierte Kompilieren des game-Pakets (tools/check.sh game). Die echte Klasse liegt in src/main/java.
public class ArenaManager implements ArenaService {
    public ArenaManager(JavaPlugin plugin) {}
    public void init(Runnable onReady) { throw new UnsupportedOperationException(); }
    public World world() { throw new UnsupportedOperationException(); }
    public Location lobbySpawn() { throw new UnsupportedOperationException(); }
    public boolean isInLobby(Location location) { throw new UnsupportedOperationException(); }
    public void applyLobbyAmbience(Player player) { throw new UnsupportedOperationException(); }
    public List<ArenaInfo> arenas() { throw new UnsupportedOperationException(); }
    public ArenaInfo byId(String id) { throw new UnsupportedOperationException(); }
    public ArenaInfo nextInRotation() { throw new UnsupportedOperationException(); }
    public void prepare(int slot, ArenaInfo arena, Consumer<ArenaInstance> onReady) { throw new UnsupportedOperationException(); }
    public ArenaInstance instance(int slot) { throw new UnsupportedOperationException(); }
    public ArenaInstance instanceAt(Location location) { throw new UnsupportedOperationException(); }
    public void shutdown() {}
}
