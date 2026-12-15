package de.marc.arena.game;

import de.marc.arena.api.StatType;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.Map;

/** Alle NamespacedKeys des Spielkerns (PDC-Tags und Attribut-Modifikatoren). */
public final class Keys {

    /** PDC (String): Mutations-ID eines Fähigkeits-Items. */
    public static NamespacedKey ABILITY;
    /** PDC (String): Art eines Lobby-Items (shop, draft, stats, ready, catalog). */
    public static NamespacedKey LOBBY_ITEM;
    /** PDC (String): ID eines Verbrauchsguts aus dem Shop. */
    public static NamespacedKey CONSUMABLE;
    /** PDC (Byte): Item gehört zur Kampfausrüstung. */
    public static NamespacedKey GEAR;
    /** Attribut-Modifikator für altes PvP (Angriffstempo). */
    public static NamespacedKey OLD_PVP;
    /** Attribut-Modifikatoren auf Waffen. */
    public static NamespacedKey WEAPON_DAMAGE;
    public static NamespacedKey WEAPON_SPEED;

    private static final Map<StatType, NamespacedKey> STAT_KEYS = new EnumMap<>(StatType.class);
    private static String namespace = "mutationsarena";

    private Keys() {}

    public static void init(Plugin plugin) {
        ABILITY = new NamespacedKey(plugin, "ability");
        LOBBY_ITEM = new NamespacedKey(plugin, "lobby_item");
        CONSUMABLE = new NamespacedKey(plugin, "consumable");
        GEAR = new NamespacedKey(plugin, "gear");
        OLD_PVP = new NamespacedKey(plugin, "core_old_pvp");
        WEAPON_DAMAGE = new NamespacedKey(plugin, "core_weapon_damage");
        WEAPON_SPEED = new NamespacedKey(plugin, "core_weapon_speed");
        namespace = OLD_PVP.getNamespace();
        for (StatType t : StatType.values()) {
            STAT_KEYS.put(t, new NamespacedKey(plugin, "core_stat_" + t.name().toLowerCase()));
        }
    }

    public static NamespacedKey stat(StatType type) { return STAT_KEYS.get(type); }

    public static NamespacedKey abilityCooldownGroup(String mutationId) {
        return new NamespacedKey(namespace, "core_cd_" + mutationId.replaceAll("[^a-z0-9_.-]", "_"));
    }

    public static String namespace() { return namespace; }
}
