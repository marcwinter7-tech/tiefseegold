package de.marc.arena.game;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/**
 * Sichert Inventar, Ort und Modus eines Spielers, bevor er in die Arena-Welt geholt wird
 * (z. B. aus ChallengeMC). Wird mit /arena verlassen oder beim Deaktivieren wiederhergestellt.
 * Liegt als Datei vor, damit auch ein Absturz nichts verliert.
 */
public final class PlayerSnapshots {

    private final Plugin plugin;
    private final File dir;

    public PlayerSnapshots(Plugin plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "snapshots");
    }

    private File file(Player p) { return new File(dir, p.getUniqueId() + ".yml"); }

    public boolean has(Player p) { return file(p).exists(); }

    /** Speichert nur, wenn noch keine Sicherung existiert (die ursprüngliche bleibt erhalten). */
    public void saveIfAbsent(Player p) {
        if (has(p)) return;
        try {
            if (!dir.exists()) dir.mkdirs();
            YamlConfiguration y = new YamlConfiguration();
            y.set("name", p.getName());
            y.set("location", p.getLocation());
            y.set("gamemode", p.getGameMode().name());
            y.set("health", p.getHealth());
            y.set("food", p.getFoodLevel());
            y.set("level", p.getLevel());
            y.set("exp", (double) p.getExp());
            List<ItemStack> contents = new ArrayList<>();
            for (ItemStack s : p.getInventory().getContents()) contents.add(s);
            y.set("inventory", contents);
            y.save(file(p));
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Sicherung für " + p.getName() + " fehlgeschlagen", e);
        }
    }

    /** Stellt die Sicherung wieder her und löscht sie. false, wenn keine existiert. */
    public boolean restore(Player p) {
        File f = file(p);
        if (!f.exists()) return false;
        try {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            List<?> raw = y.getList("inventory");
            ItemStack[] contents = new ItemStack[p.getInventory().getSize()];
            if (raw != null) {
                for (int i = 0; i < raw.size() && i < contents.length; i++) {
                    if (raw.get(i) instanceof ItemStack s) contents[i] = s;
                }
            }
            p.getInventory().clear();
            p.getInventory().setContents(contents);
            try { p.setGameMode(GameMode.valueOf(y.getString("gamemode", "SURVIVAL"))); } catch (IllegalArgumentException ignored) {}
            p.setFoodLevel(y.getInt("food", 20));
            p.setLevel(y.getInt("level", 0));
            p.setExp((float) y.getDouble("exp", 0));
            try {
                Location loc = y.getLocation("location");
                if (loc != null && loc.getWorld() != null) p.teleport(loc);
                else p.teleport(plugin.getServer().getWorlds().get(0).getSpawnLocation());
            } catch (Exception e) {
                p.teleport(plugin.getServer().getWorlds().get(0).getSpawnLocation());
            }
            double max = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) == null ? 20
                    : p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
            p.setHealth(Math.max(1, Math.min(max, y.getDouble("health", max))));
            f.delete();
            return true;
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Wiederherstellung für " + p.getName() + " fehlgeschlagen", e);
            return false;
        }
    }
}
