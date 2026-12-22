package de.marc.arena.game.match;

import de.marc.arena.api.ArenaMode;
import de.marc.arena.api.GameContext;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.PlayerStats;
import de.marc.arena.api.StatType;
import de.marc.arena.game.combat.StatApplier;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Implementierung von {@link GameContext} für ein Match. */
public final class MatchContext implements GameContext {

    private final Match match;
    /** Für Spieler außerhalb des Matches (sollte nicht vorkommen) – verhindert NullPointer in Mutationen. */
    private final Map<UUID, PlayerStats> strayStats = new HashMap<>();

    MatchContext(Match match) { this.match = match; }

    @Override public Plugin plugin() { return match.plugin(); }
    @Override public ArenaMode mode() { return match.mode(); }
    @Override public Random random() { return match.random(); }
    @Override public int round() { return match.round(); }
    @Override public boolean isCombatPhase() { return match.isCombatPhase(); }
    @Override public boolean isFighting(Player player) { return match.isFighting(player); }

    @Override
    public boolean isEnemy(Player a, Player b) {
        if (a == null || b == null || a.getUniqueId().equals(b.getUniqueId())) return false;
        ArenaPlayer x = match.player(a), y = match.player(b);
        if (x == null || y == null) return false;
        return x.side() != y.side();
    }

    @Override
    public List<Player> allies(Player player) {
        ArenaPlayer ap = match.player(player);
        if (ap == null || ap.side() == null || match.mode() == ArenaMode.FFA) return new ArrayList<>();
        List<Player> list = new ArrayList<>();
        for (ArenaPlayer o : ap.side().members()) {
            if (o == ap) continue;
            Player p = o.player();
            if (p != null && match.isFighting(p)) list.add(p);
        }
        return list;
    }

    @Override
    public List<Player> enemies(Player player) {
        ArenaPlayer ap = match.player(player);
        if (ap == null) return new ArrayList<>();
        List<Player> list = new ArrayList<>();
        for (ArenaPlayer o : match.players()) {
            if (o.side() == ap.side()) continue;
            Player p = o.player();
            if (p == null || !match.isFighting(p)) continue;
            if (match.isSandbox()) {
                if (p.getWorld().equals(player.getWorld())) list.add(p);
            } else if (o.bout() == ap.bout()) {
                list.add(p);
            }
        }
        return list;
    }

    @Override
    public List<LivingEntity> enemyTargets(Player player) {
        List<LivingEntity> list = new ArrayList<>(enemies(player));
        list.addAll(match.training().enemyBotsOf(player));
        return list;
    }

    @Override
    public boolean isEnemyTarget(Player player, Entity entity) {
        if (player == null || entity == null) return false;
        if (entity instanceof Player other) return isEnemy(player, other) && match.isFighting(other);
        TrainingBot bot = match.training().get(entity);
        return bot != null && match.training().canHit(match.player(player), bot);
    }

    @Override
    public LivingEntity nearestEnemyTarget(Player player, double maxDistance) {
        return nearestTargetFrom(player, player.getLocation(), maxDistance);
    }

    /** Nächstes Ziel (Spieler oder Trainingsgegner) des Spielers, gemessen von einem beliebigen Punkt. */
    public LivingEntity nearestTargetFrom(Player player, Location from, double maxDistance) {
        LivingEntity best = null;
        double bestSq = maxDistance * maxDistance;
        for (LivingEntity e : enemyTargets(player)) {
            if (!e.getWorld().equals(from.getWorld())) continue;
            double d = e.getLocation().distanceSquared(from);
            if (d <= bestSq) { bestSq = d; best = e; }
        }
        return best;
    }

    @Override
    public Player nearestEnemy(Player player, double maxDistance) {
        return nearestEnemyFrom(player, player.getLocation(), maxDistance);
    }

    /** Nächster Gegner des Spielers, gemessen von einem beliebigen Punkt (z. B. einer Beschwörung). */
    public Player nearestEnemyFrom(Player player, Location from, double maxDistance) {
        Player best = null;
        double bestSq = maxDistance * maxDistance;
        for (Player e : enemies(player)) {
            if (!e.getWorld().equals(from.getWorld())) continue;
            double d = e.getLocation().distanceSquared(from);
            if (d <= bestSq) { bestSq = d; best = e; }
        }
        return best;
    }

    @Override
    public Location arenaCenter(Player player) {
        ArenaPlayer ap = match.player(player);
        if (ap != null && ap.bout() != null && ap.bout().instance() != null) return ap.bout().instance().center().clone();
        if (match.isSandbox()) {
            try {
                var inst = match.arenas().instanceAt(player.getLocation());
                if (inst != null) return inst.center().clone();
            } catch (Exception ignored) {}
            return player.getLocation().clone();
        }
        return match.arenas().lobbySpawn().clone();
    }

    @Override
    public double ringRadius(Player player) {
        ArenaPlayer ap = match.player(player);
        try {
            if (ap != null && ap.bout() != null && ap.bout().instance() != null) return ap.bout().instance().ringRadius();
            var inst = match.arenas().instanceAt(player.getLocation());
            if (inst != null) return inst.ringRadius();
        } catch (Exception ignored) {}
        return 30;
    }

    @Override
    public PlayerStats stats(Player player) {
        ArenaPlayer ap = match.player(player);
        if (ap != null) return ap.stats();
        return strayStats.computeIfAbsent(player.getUniqueId(), k -> new PlayerStats());
    }

    @Override
    public void refreshStats(Player player) {
        ArenaPlayer ap = match.player(player);
        if (ap != null && player.isOnline()) StatApplier.apply(player, ap.stats());
    }

    @Override
    public List<Mutation> mutations(Player player) {
        ArenaPlayer ap = match.player(player);
        return ap == null ? Collections.emptyList() : Collections.unmodifiableList(ap.mutations());
    }

    @Override
    public boolean hasMutation(Player player, String mutationId) {
        ArenaPlayer ap = match.player(player);
        return ap != null && ap.hasMutation(mutationId);
    }

    @Override
    public int gold(Player player) {
        ArenaPlayer ap = match.player(player);
        return ap == null ? 0 : ap.gold();
    }

    @Override
    public void addGold(Player player, int amount, String reason, boolean applyBonus) {
        ArenaPlayer ap = match.player(player);
        if (ap != null) giveGold(ap, amount, reason, applyBonus);
    }

    /** Gibt Gold und gibt die tatsächliche Menge zurück. reason != null zeigt eine Actionbar-Meldung. */
    public int giveGold(ArenaPlayer ap, int amount, String reason, boolean applyBonus) {
        if (amount == 0) return 0;
        int value = amount;
        if (applyBonus && amount > 0) value = (int) Math.round(amount * (1 + Math.max(-0.9, ap.stats().get(StatType.GOLD_BONUS))));
        ap.setGold(ap.gold() + value);
        if (value > 0) ap.addGoldEarned(value);
        Player p = ap.player();
        if (p != null && reason != null) {
            actionBar(p, (value >= 0 ? "<gold>+" : "<red>") + value + " Gold <gray>(" + reason + ")");
        }
        if (p != null && value > 0) match.hud().goldGained(ap, p, value);
        return value;
    }

    @Override
    public boolean spendGold(Player player, int amount) {
        ArenaPlayer ap = match.player(player);
        if (ap == null || amount < 0 || ap.gold() < amount) return false;
        ap.setGold(ap.gold() - amount);
        return true;
    }

    @Override
    public double heal(Player player, double amount) {
        if (player == null || amount <= 0 || player.isDead()) return 0;
        ArenaPlayer ap = match.player(player);
        if (ap == null) return 0;
        if (Bukkit.getCurrentTick() < ap.healBlockedUntil()) return 0;
        double value = amount * Math.max(0, 1 + ap.stats().get(StatType.HEALING_POWER));
        double max = StatApplier.maxHealth(player);
        double before = player.getHealth();
        double after = Math.min(max, before + value);
        if (after <= before) return 0;
        player.setHealth(after);
        return after - before;
    }

    @Override
    public void blockHealing(Player player, long ticks) {
        ArenaPlayer ap = match.player(player);
        if (ap != null) ap.setHealBlockedUntil(Bukkit.getCurrentTick() + (int) Math.min(Integer.MAX_VALUE / 2, ticks));
    }

    public boolean isHealingBlocked(Player player) {
        ArenaPlayer ap = match.player(player);
        return ap != null && Bukkit.getCurrentTick() < ap.healBlockedUntil();
    }

    @Override
    public void dealDamage(Player source, LivingEntity victim, double amount, boolean trueDamage, String reason) {
        match.manager().pipeline().dealAbility(match, source, victim, amount, trueDamage, reason);
    }

    @Override
    public void registerSummon(Entity entity, Player owner) {
        if (entity == null || owner == null) return;
        match.resources().registerSummon(entity, owner.getUniqueId());
        ArenaPlayer ap = match.player(owner);
        if (ap != null) match.board().addSummon(entity, ap.side());
        entity.setPersistent(false);
    }

    @Override
    public void registerTemporary(Entity entity) {
        if (entity == null) return;
        match.resources().registerTemporary(entity);
        entity.setPersistent(false);
    }

    @Override
    public BukkitTask schedule(Runnable task, long delayTicks, long periodTicks) {
        return match.resources().schedule(task, delayTicks, periodTicks);
    }

    @Override
    public void reduceCooldown(Player player, String mutationId, double seconds) {
        ArenaPlayer ap = match.player(player);
        if (ap != null) match.abilities().reduce(ap, player, mutationId, seconds);
    }

    @Override
    public void resetCooldown(Player player, String mutationId) {
        ArenaPlayer ap = match.player(player);
        if (ap != null) match.abilities().reset(ap, player, mutationId);
    }

    @Override
    public void actionBar(Player player, String miniMessage) {
        if (player == null) return;
        actionBar(player, Text.mm(miniMessage));
    }

    /** Actionbar mit fertiger Component (z. B. Spielerköpfe, Herz-Glyphen), 2 s gesperrt gegen das HUD. */
    public void actionBar(Player player, net.kyori.adventure.text.Component c) {
        if (player == null) return;
        ArenaPlayer ap = match.player(player);
        if (ap != null) {
            ap.setActionBarLockUntil(Bukkit.getCurrentTick() + 40);
            ap.setActionBarMessage(c);
            if (match.hud().showsCards(ap, player)) { match.hud().sendNow(ap, player); return; }
        }
        player.sendActionBar(c);
    }
}
