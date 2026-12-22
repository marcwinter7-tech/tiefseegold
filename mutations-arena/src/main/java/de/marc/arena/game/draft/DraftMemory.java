package de.marc.arena.game.draft;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Merkt sich je Spieler die zuletzt angebotenen Karten (draft-verlauf.yml, über Matches hinweg), damit im Draft
 * nicht immer wieder dieselben auftauchen: frisch gesehene Karten sind fast ausgeschlossen und werden mit
 * jeder weiteren gezogenen Karte langsam wieder wahrscheinlicher.
 */
public final class DraftMemory {

    /** So viele zuletzt gezeigte Karten zählen; danach hat eine Karte wieder die volle Chance. */
    static final int MEMORY = 150;

    private static DraftMemory instance;

    private final JavaPlugin plugin;
    private final File file;
    /** neueste Karte am Ende */
    private final Map<UUID, List<String>> shown = new HashMap<>();
    private boolean dirty;

    public DraftMemory(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = plugin == null ? null : new File(plugin.getDataFolder(), "draft-verlauf.yml");
        if (file != null) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            for (String key : yaml.getKeys(false)) {
                try { shown.put(UUID.fromString(key), new ArrayList<>(yaml.getStringList(key))); } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    public static DraftMemory get(JavaPlugin plugin) {
        if (instance == null || instance.plugin != plugin) instance = new DraftMemory(plugin);
        return instance;
    }

    /** Gewicht einer Karte: 1 = lange nicht gesehen, nahe 0 = gerade erst gesehen. */
    public double weight(UUID player, String id) {
        List<String> l = shown.get(player);
        if (l == null) return 1;
        int i = l.lastIndexOf(id);
        if (i < 0) return 1;
        double age = (l.size() - 1 - i) / (double) MEMORY;
        return Math.max(0.01, Math.min(1, age * age));
    }

    public void remember(UUID player, String id) {
        List<String> l = shown.computeIfAbsent(player, k -> new ArrayList<>());
        l.remove(id);
        l.add(id);
        while (l.size() > MEMORY) l.remove(0);
        dirty = true;
    }

    public void save() {
        if (!dirty || file == null) return;
        dirty = false;
        YamlConfiguration yaml = new YamlConfiguration();
        shown.forEach((u, l) -> yaml.set(u.toString(), l));
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("draft-verlauf.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
