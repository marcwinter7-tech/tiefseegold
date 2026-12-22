package de.marc.arena.game.match;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.game.combat.StatApplier;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Ausscheiden, Kill-/Assist-Zuschreibung, Kill-Gold und Hooks rund um den Tod. */
public final class CombatTracker {

    private final Match match;

    CombatTracker(Match match) { this.match = match; }

    /** Merkt sich einen Treffer für Assists und Kill-Zuschreibung. */
    public void recordHit(ArenaPlayer victim, ArenaPlayer attacker, double damage) {
        if (victim == null || attacker == null || victim == attacker || victim.side() == attacker.side()) return;
        victim.markAttackedBy(attacker.uuid(), Bukkit.getCurrentTick());
        attacker.addDamageDealt(damage);
        victim.addDamageTaken(damage);
    }

    /** Ermittelt den Killer: direkter Angreifer, sonst letzter Angreifer der letzten X Sekunden. */
    public ArenaPlayer resolveKiller(ArenaPlayer victim, Player direct) {
        if (direct != null) {
            ArenaPlayer k = match.player(direct);
            if (k != null && k != victim && k.side() != victim.side()) return k;
        }
        UUID last = victim.lastAttacker();
        if (last != null && Bukkit.getCurrentTick() - victim.lastAttackTick() <= match.config().killCreditSeconds * 20) {
            ArenaPlayer k = match.player(last);
            if (k != null && k != victim && k.side() != victim.side()) return k;
        }
        return null;
    }

    /**
     * Spieler scheidet für diese Runde aus. causeText (ohne Killer) z. B. "ist ins Nichts gestürzt".
     */
    public void eliminate(ArenaPlayer victim, Player directKiller, DamageInfo info, String causeText) {
        if (victim == null || !victim.aliveInRound()) return;
        Player vp = victim.player();
        ArenaPlayer killer = resolveKiller(victim, directKiller);
        Player kp = killer == null ? null : killer.player();
        Bout bout = victim.bout();

        if (match.isSandbox()) {
            sandboxDeath(victim, vp, killer, kp);
            return;
        }

        victim.setAliveInRound(false);
        victim.addDeath();
        if (vp != null && vp.isOnline()) match.loadouts().harvest(victim, vp);
        match.noteEliminated(bout, victim.side());

        // Nachricht
        String vName = victim.side().color().tag() + victim.name();
        if (killer != null) {
            // Kill-Feed: "Killer [Waffe] Opfer" in Teamfarben
            broadcastBout(bout, "<dark_red>☠ " + killer.side().color().tag() + killer.name() + " " + weaponTag(killer, kp, info) + " " + vName);
            match.noteLastKill("Letzter Kill: " + killer.name() + " ⚔ " + victim.name());
        } else {
            broadcastBout(bout, "<dark_red>☠ " + vName + " <gray>" + (causeText == null ? "ist ausgeschieden" : causeText) + ".");
        }

        // Effekte
        if (vp != null) {
            Location loc = vp.getLocation();
            if (kp != null && de.marc.arena.game.cosmetic.CosmeticService.get() != null) de.marc.arena.game.cosmetic.CosmeticService.get().killEffect(kp, loc);
            vp.getWorld().spawnParticle(Particle.SOUL, loc.clone().add(0, 1, 0), 30, 0.4, 0.8, 0.4, 0.05);
            vp.getWorld().spawnParticle(Particle.LARGE_SMOKE, loc.clone().add(0, 1, 0), 20, 0.3, 0.6, 0.3, 0.02);
            vp.getWorld().playSound(loc, Sound.ENTITY_PLAYER_DEATH, 1f, 1f);
            vp.getWorld().playSound(loc, Sound.BLOCK_BELL_RESONATE, 0.6f, 1.6f);
            match.showTitle(vp, "<red><bold>AUSGESCHIEDEN", killer == null ? "<gray>Du schaust bis zum Rundenende zu" : "<gray>von " + killer.name(), 5, 50, 10);
        }

        // Kill
        if (killer != null) {
            killer.addKill();
            int got = match.context().giveGold(killer, match.config().killGold, "Kill", true);
            // Arena-Laune „Kopfgeld“: Belohnung für den Kill am markierten Spieler
            if (vp != null && vp.getScoreboardTags().remove(de.marc.arena.arena.event.BountyEvent.TAG)) {
                int bounty = match.context().giveGold(killer, 250, "Kopfgeld", false);
                broadcastBout(bout, "<#FFD15C><bold>♛ Kopfgeld!</bold> " + killer.side().color().tag() + killer.name()
                        + " <gray>kassiert <gold>" + bounty + " Gold <gray>für " + vName + "<gray>.");
                vp.removePotionEffect(org.bukkit.potion.PotionEffectType.GLOWING);
            }
            // Kill-Serie: ab Runde 4 wird der Spieler mit 3+ Kills in Folge markiert
            if (killer.streak() == 3 && match.round() >= 4 && bout != null && bout.instance() != null && !match.isSandbox()) {
                bout.instance().triggerEvent("kopfgeld:" + killer.uuid());
            }
            if (kp != null) {
                kp.playSound(kp.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 1f, 0.8f);
                match.hud().killTitle(kp, vName, got);
                if (vp != null) match.hooks().kill(killer, vp);
            }
        }
        // Assists
        int now = Bukkit.getCurrentTick();
        List<ArenaPlayer> assisters = new ArrayList<>();
        for (Map.Entry<UUID, Integer> e : victim.recentDamagers().entrySet()) {
            if (now - e.getValue() > match.config().assistSeconds * 20) continue;
            ArenaPlayer a = match.player(e.getKey());
            if (a == null || a == killer || a == victim || a.side() == victim.side()) continue;
            assisters.add(a);
        }
        for (ArenaPlayer a : assisters) {
            a.addAssist();
            match.context().giveGold(a, match.config().assistGold, "Assist", true);
            if (a.player() != null && vp != null) match.hooks().assist(a, vp);
        }
        // Hooks des Opfers und seiner Verbündeten
        match.hooks().death(victim, kp);
        if (vp != null) {
            for (ArenaPlayer ally : victim.side().members()) {
                if (ally == victim) continue;
                Player allyP = ally.player();
                if (allyP != null && match.isFighting(allyP)) match.hooks().allyDeath(ally, vp);
            }
        }
        victim.clearCombatMemory();

        if (vp != null && vp.isOnline()) {
            Location at = vp.getLocation().clone().add(0, 2, 0);
            match.makeSpectator(victim, vp, at);
            vp.setHealth(StatApplier.maxHealth(vp));
        }
        match.checkBout(bout);
    }

    /** "[Waffe]" für den Kill-Feed: Fähigkeit, Fernkampfwaffe oder Item in der Hand. */
    public static String weaponTag(ArenaPlayer killer, Player kp, DamageInfo info) {
        if (info != null && info.isAbility() && killer != null) {
            for (de.marc.arena.api.Mutation m : killer.mutations()) {
                if (info.reason() != null && info.reason().contains(m.id())) return "<dark_gray>[" + Text.color(m.rarity()) + "✦ Mutation<dark_gray>]"   /* Name bleibt geheim, nur die Seltenheit */;
            }
            return "<dark_gray>[<light_purple>✦ Fähigkeit<dark_gray>]";
        }
        org.bukkit.inventory.ItemStack hand = kp == null ? null : kp.getInventory().getItemInMainHand();
        if (info != null && info.isProjectile()) {
            if (hand != null && (hand.getType() == org.bukkit.Material.BOW || hand.getType() == org.bukkit.Material.CROSSBOW
                    || hand.getType() == org.bukkit.Material.TRIDENT)) {
                return "<dark_gray>[<white><lang:" + hand.getType().translationKey() + "><dark_gray>]";
            }
            return "<dark_gray>[<white>🏹<dark_gray>]";
        }
        if (hand == null || hand.getType().isAir()) return "<dark_gray>[<white>Faust<dark_gray>]";
        return "<dark_gray>[<white><lang:" + hand.getType().translationKey() + "><dark_gray>]";
    }

    private void sandboxDeath(ArenaPlayer victim, Player vp, ArenaPlayer killer, Player kp) {
        victim.addDeath();
        if (killer != null) {
            killer.addKill();
            if (kp != null && vp != null) match.hooks().kill(killer, vp);
        }
        match.hooks().death(victim, kp);
        victim.clearCombatMemory();
        if (vp != null) {
            de.marc.arena.game.match.PlayerStates.reset(vp);
            vp.getWorld().playSound(vp.getLocation(), Sound.ITEM_TOTEM_USE, 0.6f, 1.4f);
            match.context().actionBar(vp, "<red>Du wärst ausgeschieden <gray>(Testmodus – volle Heilung)" + (killer != null ? " <dark_gray>· von " + killer.name() : ""));
        }
    }

    private void broadcastBout(Bout bout, String msg) {
        for (ArenaPlayer ap : match.players()) {
            Player p = ap.player();
            if (p == null) continue;
            // Alle sehen Kills ihres Duells; Meldungen anderer Duelle gedimmt
            if (bout == null || ap.bout() == bout || ap.bout() == null) de.marc.arena.game.util.Chat.send(p, Text.msg(msg));
            else de.marc.arena.game.util.Chat.send(p, Text.msg("<dark_gray>[Duell " + (bout.slot() + 1) + "]</dark_gray> " + msg));
        }
    }
}
