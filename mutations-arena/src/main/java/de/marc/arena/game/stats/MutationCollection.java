package de.marc.arena.game.stats;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Sammlung je Spieler: welche Mutationen er schon einmal im Draft gezogen hat (collection.yml).
 * Das Museum zeigt nur diese Mutationen aufgedeckt, alle anderen als Silhouette.
 */
public final class MutationCollection {

    private static MutationCollection instance;

    public static MutationCollection get() { return instance; }

    private final JavaPlugin plugin;
    private final File file;
    private final Map<UUID, Set<String>> data = new HashMap<>();
    /** Setzt man in der config.yml "museum.alle-freigeschaltet: true", sieht jeder alles (zum Testen). */
    private final boolean allUnlocked;

    public MutationCollection(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "collection.yml");
        this.allUnlocked = plugin.getConfig().getBoolean("museum.alle-freigeschaltet", false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            try {
                data.put(UUID.fromString(key), new LinkedHashSet<>(yaml.getStringList(key)));
            } catch (IllegalArgumentException ignored) {
                // kaputter Eintrag: überspringen
            }
        }
        instance = this;
    }

    public boolean has(UUID player, String mutationId) {
        if (allUnlocked) return true;
        Set<String> set = data.get(player);
        return set != null && set.contains(mutationId);
    }

    public Set<String> of(UUID player) {
        return Collections.unmodifiableSet(data.getOrDefault(player, Set.of()));
    }

    public int count(UUID player) { return data.getOrDefault(player, Set.of()).size(); }

    /** @return true, wenn die Mutation für den Spieler neu ist. */
    public boolean add(UUID player, String mutationId) {
        boolean added = data.computeIfAbsent(player, k -> new LinkedHashSet<>()).add(mutationId);
        if (added) save();
        return added;
    }

    public void reset(UUID player) {
        if (data.remove(player) != null) save();
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        data.forEach((uuid, set) -> yaml.set(uuid.toString(), set.stream().toList()));
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("collection.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
