package de.marc.arena.game.stats;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/** Dauerhafte Statistiken aller Spieler in stats.yml. */
public final class HallOfFame {

    public record Entry(UUID uuid, String name, int matches, int wins, int kills, int deaths, int assists,
                        long damage, long gold, int legendary, int mythic, int bestKills, int roundsWon) {
        public double kd() { return deaths == 0 ? kills : kills / (double) deaths; }
    }

    private final Plugin plugin;
    private final File file;
    private final YamlConfiguration yaml;

    public HallOfFame(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void record(UUID uuid, String name, boolean won, int kills, int deaths, int assists, double damage,
                       int gold, int roundsWon) {
        String p = "spieler." + uuid + ".";
        yaml.set(p + "name", name);
        inc(p + "matches", 1);
        if (won) inc(p + "siege", 1);
        inc(p + "kills", kills);
        inc(p + "tode", deaths);
        inc(p + "assists", assists);
        inc(p + "schaden", Math.round(damage));
        inc(p + "gold", gold);
        inc(p + "runden-gewonnen", roundsWon);
        if (kills > yaml.getInt(p + "beste-kills", 0)) yaml.set(p + "beste-kills", kills);
    }

    /** Zählt eine gezogene legendäre/mythische Karte sofort (auch bei Abbruch). */
    public void countDraw(UUID uuid, String name, boolean mythic) {
        String p = "spieler." + uuid + ".";
        yaml.set(p + "name", name);
        inc(p + (mythic ? "gezogen-mythisch" : "gezogen-legendaer"), 1);
    }

    /** Zählt eine gezogene Sonderkarte (verflucht, secret, göttlich, glitch, evolution). */
    public void countSpecial(UUID uuid, String name, de.marc.arena.api.Rarity rarity) {
        String p = "spieler." + uuid + ".";
        yaml.set(p + "name", name);
        inc(p + switch (rarity) {
            case SECRET -> "gezogen-secret";
            case DIVINE -> "gezogen-goettlich";
            case GLITCH -> "gezogen-glitch";
            case EVOLUTION -> "gezogen-evolution";
            default -> "gezogen-verflucht";
        }, 1);
    }

    /** Roher Zähler (z. B. "gezogen-secret"). */
    public long counter(UUID uuid, String key) { return yaml.getLong("spieler." + uuid + "." + key, 0); }

    private void inc(String path, long by) { yaml.set(path, yaml.getLong(path, 0) + by); }

    public void save() {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "stats.yml konnte nicht gespeichert werden", e);
        }
    }

    public Entry get(UUID uuid) {
        ConfigurationSection s = yaml.getConfigurationSection("spieler." + uuid);
        return s == null ? null : read(uuid, s);
    }

    public List<Entry> all() {
        List<Entry> list = new ArrayList<>();
        ConfigurationSection root = yaml.getConfigurationSection("spieler");
        if (root == null) return list;
        for (String key : root.getKeys(false)) {
            try {
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s != null) list.add(read(UUID.fromString(key), s));
            } catch (IllegalArgumentException ignored) {}
        }
        return list;
    }

    public List<Entry> top(int n) {
        List<Entry> list = all();
        list.sort(Comparator.comparingInt(Entry::wins).reversed().thenComparing(Comparator.comparingInt(Entry::kills).reversed()));
        return list.subList(0, Math.min(n, list.size()));
    }

    private static Entry read(UUID uuid, ConfigurationSection s) {
        return new Entry(uuid, s.getString("name", "?"), s.getInt("matches"), s.getInt("siege"), s.getInt("kills"),
                s.getInt("tode"), s.getInt("assists"), s.getLong("schaden"), s.getLong("gold"),
                s.getInt("gezogen-legendaer"), s.getInt("gezogen-mythisch"), s.getInt("beste-kills"), s.getInt("runden-gewonnen"));
    }
}
