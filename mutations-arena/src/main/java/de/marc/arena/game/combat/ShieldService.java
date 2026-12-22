package de.marc.arena.game.combat;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.shop.ShopCatalog;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Schild aus dem Shop: blockt wie Vanilla von vorn, hat aber eine Haltbarkeit je Stufe. Ist sie aufgebraucht,
 * zerbricht der Schild für einige Sekunden und kommt voll zurück. Ohne Treffer lädt er sich langsam auf.
 */
public final class ShieldService implements Listener {

    /** Länge des Haltbarkeitsbalkens am Item. */
    public static final int BAR = 100;
    private static final double[] CAPACITY = {16, 24, 34, 46};
    private static final int[] BREAK_TICKS = {220, 200, 180, 160};
    /** So lange nach dem letzten Treffer beginnt das Aufladen, dann dieser Anteil je halbe Sekunde. */
    private static final int REGEN_DELAY = 80;
    private static final double REGEN = 0.03;

    private static final class State { double used; int lastHit; int brokenUntil; }

    private final GameManager manager;
    private static final Map<UUID, State> STATES = new HashMap<>();

    public ShieldService(GameManager manager) {
        this.manager = manager;
        Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 10L, 10L);
    }

    public static double capacity(int level) { return CAPACITY[Math.max(1, Math.min(CAPACITY.length, level)) - 1]; }
    public static int breakTicks(int level) { return BREAK_TICKS[Math.max(1, Math.min(BREAK_TICKS.length, level)) - 1]; }

    /** Neue Runde: Schild ist voll. */
    public static void reset(Player p) {
        STATES.remove(p.getUniqueId());
        p.setCooldown(Material.SHIELD, 0);
    }

    /** Ein Treffer wurde geblockt. raw = Schaden vor dem allgemeinen Schadensfaktor. */
    void blocked(Match match, ArenaPlayer ap, Player victim, LivingEntity attacker, double raw, boolean melee, boolean mace) {
        int level = ap.loadout().level(ShopCatalog.SHIELD);
        if (level <= 0) return;
        State s = STATES.computeIfAbsent(victim.getUniqueId(), k -> new State());
        s.lastHit = Bukkit.getCurrentTick();
        s.used += raw * manager.config().damageTaken * (mace ? 2 : 1);
        if (s.used >= capacity(level)) {
            s.brokenUntil = Bukkit.getCurrentTick() + breakTicks(level);
            victim.clearActiveItem();
            victim.setCooldown(Material.SHIELD, breakTicks(level));
            victim.getWorld().playSound(victim.getLocation(), Sound.ITEM_SHIELD_BREAK, 1f, 0.9f);
            victim.getWorld().spawnParticle(Particle.ITEM, victim.getEyeLocation().add(victim.getLocation().getDirection().multiply(0.6)), 18, 0.25, 0.3, 0.25, 0.08, new ItemStack(Material.SHIELD));
            match.context().actionBar(victim, "<red><bold>Schild zerbrochen!</bold> <gray>Zurück in " + breakTicks(level) / 20 + " s");
        }
        show(victim, s, level);
        if (!melee || attacker == null) return;
        int bash = ap.loadout().level(ShopCatalog.SHIELD_BASH);
        if (bash > 0) {
            Vector v = attacker.getLocation().toVector().subtract(victim.getLocation().toVector()).setY(0);
            if (v.lengthSquared() > 1e-4) match.resources().schedule(() -> {
                if (attacker.isValid()) attacker.setVelocity(v.clone().normalize().multiply(0.45 + 0.3 * bash).setY(0.28));
            }, 1, 0);
        }
        int spikes = ap.loadout().level(ShopCatalog.SHIELD_SPIKES);
        if (spikes > 0) match.resources().schedule(() -> manager.pipeline().dealAbility(match, victim, attacker, raw * 0.10 * spikes, false, "dornen:schild"), 1, 0);
    }

    private void tick() {
        Match match = manager.match();
        if (match == null) { STATES.clear(); return; }
        int now = Bukkit.getCurrentTick();
        for (Map.Entry<UUID, State> e : STATES.entrySet()) {
            State s = e.getValue();
            Player p = Bukkit.getPlayer(e.getKey());
            ArenaPlayer ap = p == null ? null : match.player(p);
            if (ap == null || s.used <= 0 || !match.isFighting(p)) continue;
            int level = ap.loadout().level(ShopCatalog.SHIELD);
            if (s.brokenUntil > 0) {
                if (now < s.brokenUntil) continue;
                s.brokenUntil = 0;
                s.used = 0;
                p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 0.8f, 1.2f);
            } else if (now - s.lastHit >= REGEN_DELAY && !p.isBlocking()) {
                s.used = Math.max(0, s.used - capacity(level) * REGEN);
            } else continue;
            show(p, s, level);
        }
    }

    /** Haltbarkeitsbalken am Schild (egal in welchem Slot er steckt). */
    private void show(Player p, State s, int level) {
        int dmg = (int) Math.max(0, Math.min(BAR - 1, Math.round(s.used / capacity(level) * BAR)));
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType() != Material.SHIELD || !(it.getItemMeta() instanceof Damageable d) || d.getDamage() == dmg) continue;
            d.setDamage(dmg);
            it.setItemMeta(d);
            inv.setItem(i, it);
        }
    }

    /** Die Haltbarkeit rechnet nur dieser Dienst. */
    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent e) {
        if (e.getItem().getType() == Material.SHIELD && manager.inArenaWorld(e.getPlayer())) e.setCancelled(true);
    }
}
