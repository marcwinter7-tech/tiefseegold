package de.marc.arena.game.match;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.PlayerStats;
import de.marc.arena.game.draft.DraftOffer;
import de.marc.arena.game.shop.Loadout;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Zustand eines Spielers für die Dauer eines Matches. */
public final class ArenaPlayer {

    private final UUID uuid;
    private String name;
    private Side side;

    private final PlayerStats stats = new PlayerStats();
    private final List<Mutation> mutations = new ArrayList<>();
    private final Loadout loadout = new Loadout();
    private final Set<String> talismans = new LinkedHashSet<>();
    /** Im Draft gewählt, während der Spieler offline war – wird beim Rejoin vergeben. */
    private final List<String> pendingMutations = new ArrayList<>();

    private int gold;
    private int goldEarned;
    private int kills, deaths, assists;
    private int streak;
    private double damageDealt, damageTaken;
    private int rerollTokens;

    private boolean aliveInRound;
    private Bout bout;
    private boolean ready;
    private DraftOffer draft;

    /** Mutations-ID -> Server-Tick, ab dem die Fähigkeit wieder bereit ist. */
    private final Map<String, Integer> cooldowns = new HashMap<>();
    private int healBlockedUntil;
    /** Angreifer-UUID -> letzter Tick, in dem er Schaden gemacht hat. */
    private final Map<UUID, Integer> recentDamagers = new HashMap<>();
    private UUID lastAttacker;
    private int lastAttackTick = -100000;
    private int actionBarLockUntil;

    public ArenaPlayer(Player player) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
    }

    public UUID uuid() { return uuid; }
    public String name() { return name; }
    public void setName(String name) { this.name = name; }
    public Side side() { return side; }
    public void setSide(Side side) { this.side = side; }

    public Player player() { return Bukkit.getPlayer(uuid); }
    public boolean isOnline() { Player p = player(); return p != null && p.isOnline(); }

    public PlayerStats stats() { return stats; }
    public List<Mutation> mutations() { return mutations; }

    /** Hat bereits eine Secret-Mutation (höchstens eine pro Match). */
    public boolean hasSecret() {
        for (Mutation m : mutations) if (m.rarity() == de.marc.arena.api.Rarity.SECRET) return true;
        return false;
    }
    public boolean hasMutation(String id) {
        for (Mutation m : mutations) if (m.id().equals(id)) return true;
        return pendingMutations.contains(id);
    }
    public Set<String> mutationIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (Mutation m : mutations) ids.add(m.id());
        ids.addAll(pendingMutations);
        return ids;
    }
    public Loadout loadout() { return loadout; }
    public Set<String> talismans() { return talismans; }
    public List<String> pendingMutations() { return pendingMutations; }

    public int gold() { return gold; }
    public void setGold(int gold) { this.gold = Math.max(0, gold); }
    public int goldEarned() { return goldEarned; }
    public void addGoldEarned(int amount) { goldEarned += Math.max(0, amount); }

    public int kills() { return kills; }
    public int streak() { return streak; }
    public void resetStreak() { streak = 0; }

    public void addKill() { streak++; kills++; }
    public int deaths() { return deaths; }
    public void addDeath() { streak = 0; deaths++; }
    public int assists() { return assists; }
    public void addAssist() { assists++; }
    public double damageDealt() { return damageDealt; }
    public void addDamageDealt(double d) { damageDealt += Math.max(0, d); }
    public double damageTaken() { return damageTaken; }
    public void addDamageTaken(double d) { damageTaken += Math.max(0, d); }

    public int rerollTokens() { return rerollTokens; }
    public void setRerollTokens(int tokens) { this.rerollTokens = Math.max(0, tokens); }

    public boolean aliveInRound() { return aliveInRound; }
    public void setAliveInRound(boolean alive) { this.aliveInRound = alive; }
    public Bout bout() { return bout; }
    public void setBout(Bout bout) { this.bout = bout; }
    public boolean ready() { return ready; }
    public void setReady(boolean ready) { this.ready = ready; }
    public DraftOffer draft() { return draft; }
    public void setDraft(DraftOffer draft) { this.draft = draft; }

    public Map<String, Integer> cooldowns() { return cooldowns; }
    public int healBlockedUntil() { return healBlockedUntil; }
    public void setHealBlockedUntil(int tick) { this.healBlockedUntil = Math.max(this.healBlockedUntil, tick); }
    public void clearHealBlock() { this.healBlockedUntil = 0; }

    public Map<UUID, Integer> recentDamagers() { return recentDamagers; }
    public UUID lastAttacker() { return lastAttacker; }
    public int lastAttackTick() { return lastAttackTick; }
    public void markAttackedBy(UUID attacker, int tick) {
        recentDamagers.put(attacker, tick);
        lastAttacker = attacker;
        lastAttackTick = tick;
    }
    public void clearCombatMemory() {
        recentDamagers.clear();
        lastAttacker = null;
        lastAttackTick = -100000;
    }
    /** Letzte Actionbar-Meldung (die Pack-HUD zeigt sie neben den Mutations-Karten weiter an). */
    private net.kyori.adventure.text.Component actionBarMessage;
    /** Pack-HUD: Tick, bis zu dem eine Mutation "bereit" aufblitzt (je Mutations-ID). */
    private final Map<String, Integer> readyFlash = new java.util.HashMap<>();
    private int lastGoldSoundTick;

    public net.kyori.adventure.text.Component actionBarMessage() { return actionBarMessage; }
    public void setActionBarMessage(net.kyori.adventure.text.Component c) { this.actionBarMessage = c; }
    public Map<String, Integer> readyFlash() { return readyFlash; }
    public int lastGoldSoundTick() { return lastGoldSoundTick; }
    public void setLastGoldSoundTick(int tick) { this.lastGoldSoundTick = tick; }

    public int actionBarLockUntil() { return actionBarLockUntil; }
    public void setActionBarLockUntil(int tick) { this.actionBarLockUntil = tick; }
}
