package de.marc.arena.api;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Random;

/**
 * Alles, was eine Mutation über das laufende Match wissen oder tun darf.
 * Implementiert vom Spielkern (Paket game).
 */
public interface GameContext {

    Plugin plugin();
    ArenaMode mode();
    Random random();

    /** Aktuelle Rundennummer, ab 1. */
    int round();
    /** true während der Kampfphase (nicht in Lobby/Shop/Draft). */
    boolean isCombatPhase();
    /** true, wenn der Spieler gerade lebend in einer Arena kämpft. */
    boolean isFighting(Player player);

    boolean isEnemy(Player a, Player b);
    /** Lebende, kämpfende Teamkameraden (ohne den Spieler selbst). Im FFA immer leer. */
    List<Player> allies(Player player);
    /** Lebende, kämpfende Gegner in derselben Arena-Instanz. */
    List<Player> enemies(Player player);
    /** Nächster lebender Gegner in Reichweite oder null. */
    Player nearestEnemy(Player player, double maxDistance);

    /**
     * Alle angreifbaren Ziele des Spielers in seiner Arena: gegnerische Spieler UND (im Solo-Training)
     * Trainingsgegner. Fähigkeiten, die Gegner treffen/verlangsamen/ziehen, sollen DIESE Liste benutzen,
     * damit sie auch im Einzelspieler-Training funktionieren.
     */
    default List<LivingEntity> enemyTargets(Player player) { return new java.util.ArrayList<>(enemies(player)); }

    /** Ist die Entität ein angreifbares Ziel des Spielers (gegnerischer Spieler oder Trainingsgegner)? */
    default boolean isEnemyTarget(Player player, Entity entity) {
        return entity instanceof Player other && isEnemy(player, other);
    }

    /** Nächstes angreifbares Ziel (Spieler oder Trainingsgegner) in Reichweite oder null. */
    default LivingEntity nearestEnemyTarget(Player player, double maxDistance) {
        LivingEntity best = null;
        double bestSq = maxDistance * maxDistance;
        for (LivingEntity e : enemyTargets(player)) {
            if (!e.getWorld().equals(player.getWorld())) continue;
            double d = e.getLocation().distanceSquared(player.getLocation());
            if (d <= bestSq) { bestSq = d; best = e; }
        }
        return best;
    }

    /** Mittelpunkt der Arena, in der der Spieler kämpft (oder Lobby-Spawn). */
    Location arenaCenter(Player player);
    /** Aktueller Radius des Feuerrings dieser Arena. */
    double ringRadius(Player player);

    PlayerStats stats(Player player);
    /** Überträgt Attribut-Werte (MAX_HEALTH, MOVE_SPEED, SIZE, ...) auf den Spieler. */
    void refreshStats(Player player);

    List<Mutation> mutations(Player player);
    boolean hasMutation(Player player, String mutationId);

    int gold(Player player);
    /** Gibt Gold (GOLD_BONUS wird angewendet, wenn applyBonus true ist). */
    void addGold(Player player, int amount, String reason, boolean applyBonus);
    /** Zieht Gold ab, wenn genug da ist. */
    boolean spendGold(Player player, int amount);

    /** Heilt unter Berücksichtigung von HEALING_POWER und Heilungs-Blockaden. Gibt die tatsächliche Heilung zurück. */
    double heal(Player player, double amount);
    /** Verhindert jede Heilung des Spielers für die angegebene Zeit (Ticks). */
    void blockHealing(Player player, long ticks);

    /**
     * Fügt Fähigkeits-Schaden zu. Läuft durch die Pipeline (Reduktion, onDamaged-Hooks des Opfers,
     * Tod/Kill-Zuschreibung), aber NICHT durch die onAttack-Hooks des Angreifers (keine Endlosschleifen).
     */
    void dealDamage(Player source, LivingEntity victim, double amount, boolean trueDamage, String reason);

    /** Kreatur gehört zum Spieler: ihr Schaden zählt als seiner, sie greift ihn/Verbündete nicht an, wird am Rundenende entfernt. */
    void registerSummon(Entity entity, Player owner);
    /** Entität (z. B. Effekt-ArmorStand, Block-Display) wird am Rundenende automatisch entfernt. */
    void registerTemporary(Entity entity);

    /** Wiederholende/verzögerte Aufgabe, die am Rundenende automatisch abgebrochen wird. period <= 0 = einmalig. */
    BukkitTask schedule(Runnable task, long delayTicks, long periodTicks);

    /** Verkürzt die laufende Abklingzeit einer aktiven Mutation um Sekunden (alle aktiven, wenn mutationId null). */
    void reduceCooldown(Player player, String mutationId, double seconds);
    /** Setzt die Abklingzeit einer aktiven Mutation zurück. */
    void resetCooldown(Player player, String mutationId);

    /** Kurzer Text über der Hotbar. */
    void actionBar(Player player, String miniMessage);
}
