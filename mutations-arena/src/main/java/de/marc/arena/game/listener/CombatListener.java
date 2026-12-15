package de.marc.arena.game.listener;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;

import java.util.UUID;

/** Projektil-Hooks, Beschwörungs-Zielwahl und Aufräumen getöteter Beschwörungen. */
public final class CombatListener implements Listener {

    private final GameManager manager;

    public CombatListener(GameManager manager) { this.manager = manager; }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent e) {
        Match match = manager.match();
        if (match == null) return;
        Projectile pr = e.getEntity();
        if (!(pr.getShooter() instanceof Player p)) return;
        ArenaPlayer ap = match.player(p);
        if (ap == null) return;
        // Verschossene Pfeile sind verbraucht (kein Aufheben); Dreizack darf zurück
        if (pr instanceof AbstractArrow arrow && !(pr instanceof Trident) && !match.isSandbox()) {
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
        if (match.isFighting(p)) match.hooks().shoot(ap, pr);
    }

    @EventHandler
    public void onHit(ProjectileHitEvent e) {
        Match match = manager.match();
        if (match == null) return;
        Projectile pr = e.getEntity();
        if (!(pr.getShooter() instanceof Player p)) return;
        ArenaPlayer ap = match.player(p);
        if (ap == null || !match.isFighting(p)) return;
        match.hooks().projectileHit(ap, pr, e.getHitEntity());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent e) {
        Match match = manager.match();
        if (match == null) return;
        Entity target = e.getTarget();
        de.marc.arena.game.match.TrainingBot bot = match.training().get(e.getEntity());
        if (bot != null) {
            if (target != null && !match.training().validTarget(bot, target)) e.setCancelled(true);
            return;
        }
        UUID owner = match.resources().ownerOf(e.getEntity());
        if (owner == null) {
            // Fremde Mobs greifen keine Zuschauer/Lobby-Spieler an
            if (target instanceof Player tp && match.player(tp) != null && !match.isFighting(tp)) e.setCancelled(true);
            return;
        }
        if (target == null) return;
        Player ownerP = org.bukkit.Bukkit.getPlayer(owner);
        if (target instanceof Player tp) {
            if (tp.getUniqueId().equals(owner) || ownerP == null || !match.context().isEnemy(ownerP, tp) || !match.isFighting(tp)) {
                e.setCancelled(true);
            }
            return;
        }
        if (match.training().isBot(target)) {
            if (ownerP == null || !match.context().isEnemyTarget(ownerP, target)) e.setCancelled(true);
            return;
        }
        UUID targetOwner = match.resources().ownerOf(target);
        if (targetOwner != null && ownerP != null) {
            Player to = org.bukkit.Bukkit.getPlayer(targetOwner);
            if (targetOwner.equals(owner) || to == null || !match.context().isEnemy(ownerP, to)) e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(org.bukkit.event.entity.EntityTransformEvent e) {
        Match match = manager.match();
        if (match != null && (match.training().isBot(e.getEntity()) || match.resources().ownerOf(e.getEntity()) != null)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(org.bukkit.event.entity.EntityCombustEvent e) {
        // Trainingsgegner brennen nicht in der Sonne (Feuerring/Lava zünden weiterhin über Schaden)
        Match match = manager.match();
        if (match != null && match.training().isBot(e.getEntity()) && !(e instanceof org.bukkit.event.entity.EntityCombustByBlockEvent)
                && !(e instanceof org.bukkit.event.entity.EntityCombustByEntityEvent)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent e) {
        if (e.getEntity() instanceof Player) return;
        Match match = manager.match();
        if (match != null && match.training().isBot(e.getEntity())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
            match.training().handleDeath(e.getEntity());
            return;
        }
        if (match != null && match.resources().ownerOf(e.getEntity()) != null) {
            match.resources().forgetSummon(e.getEntity());
            e.getDrops().clear();
            e.setDroppedExp(0);
        } else if (manager.inArenaWorld(e.getEntity())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
        }
    }
}
