package de.marc.arena.game.combat;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.StatType;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.TrainingBot;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.projectiles.ProjectileSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Schadens-Pipeline laut DESIGN.md Abschnitt 7:
 * Lobby/Teamschaden → DamageInfo → Ausweichen → Angreifer-Werte + Krit → onAttack → onDamaged →
 * Reduktion → Schaden setzen → tödlich? (onLethalDamage / Ausscheiden) → Lebensraub, Dornen.
 */
public final class DamagePipeline implements Listener {
    /** Ab diesem Schaden wirkt der Streitkolben-Bonus nur noch zur Hälfte. */
    private static final double MACE_SOFT_CAP = 14.0;


    private record Attacker(Player player, Projectile projectile, boolean summon, boolean ability, String reason, TrainingBot bot) {
        Attacker(Player player, Projectile projectile, boolean summon, boolean ability, String reason) {
            this(player, projectile, summon, ability, reason, null);
        }
    }

    private final GameManager manager;
    /** Gerade laufender Fähigkeits-Schaden (dealDamage) – vom Listener erkannt und nicht erneut verarbeitet. */
    private DamageInfo pendingAbility;
    private Entity pendingVictim;

    /** Aufladung des letzten Schlags (Schlag-Cooldown 0–1) und der Tick dazu – vor dem Zurücksetzen gemessen. */
    private final Map<UUID, double[]> swings = new HashMap<>();

    private final ShieldService shield;

    public DamagePipeline(GameManager manager) {
        this.manager = manager;
        this.shield = new ShieldService(manager);
    }

    public ShieldService shield() { return shield; }

    /** Hat der Getroffene diesen Schaden mit dem Schild abgefangen? */
    @SuppressWarnings("deprecation")
    private static boolean isBlocked(EntityDamageEvent e) {
        return e.isApplicable(EntityDamageEvent.DamageModifier.BLOCKING) && e.getDamage(EntityDamageEvent.DamageModifier.BLOCKING) < 0;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPreAttack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e) {
        swings.put(e.getPlayer().getUniqueId(), new double[]{e.getPlayer().getAttackCooldown(), org.bukkit.Bukkit.getCurrentTick()});
    }

    /** Aufladung des gerade ausgeführten Nahkampfschlags (1 = voll); ohne frische Messung 1. */
    private double charge(Player p) {
        double[] s = swings.get(p.getUniqueId());
        if (s == null || org.bukkit.Bukkit.getCurrentTick() - s[1] > 1) return 1;
        return Math.max(0, Math.min(1, s[0]));
    }

    // ------------------------------------------------------------------ Event

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        Entity entity = e.getEntity();
        Match match = manager.match();

        if (pendingAbility != null && entity == pendingVictim && match != null) {
            DamageInfo info = pendingAbility;
            pendingAbility = null;
            pendingVictim = null;
            if (entity instanceof Player vp && isBlocked(e)) {
                if (info.isTrueDamage()) e.setDamage(EntityDamageEvent.DamageModifier.BLOCKING, 0);
                else {
                    ArenaPlayer vap = match.player(vp);
                    if (vap != null) shield.blocked(match, vap, vp, null, info.damage() / Math.max(0.01, manager.config().damageTaken), false, false);
                    return;
                }
            }
            applyFinal(match, e, info);
            return;
        }
        if (e.getCause() == DamageCause.ENTITY_SWEEP_ATTACK && (match != null || manager.inArenaWorld(entity))) {
            e.setCancelled(true);
            return;
        }
        if (match == null || match.finished()) {
            if (entity instanceof Player && manager.inLobby(entity.getLocation())) e.setCancelled(true);
            return;
        }
        if (entity instanceof Player victim) {
            handlePlayer(match, e, victim);
        } else if (entity instanceof LivingEntity living && !(entity instanceof ArmorStand && match.resources().ownerOf(entity) == null)) {
            handleEntity(match, e, living);
        } else if (manager.inArenaWorld(entity) && e instanceof EntityDamageByEntityEvent) {
            e.setCancelled(true); // Deko (Rahmen, Rüstungsständer) schützen
        }
    }

    private void handlePlayer(Match match, EntityDamageEvent e, Player victim) {
        ArenaPlayer vap = match.player(victim);
        if (vap == null) {
            if (manager.inLobby(victim.getLocation()) || manager.inArenaWorld(victim)) e.setCancelled(true);
            return;
        }
        if (!match.isFighting(victim) || manager.admin().god(victim.getUniqueId())) {
            e.setCancelled(true);
            return;
        }
        Attacker att = resolve(match, e);
        if (att.bot != null && !match.training().validTarget(att.bot, victim)) { e.setCancelled(true); return; }
        if (att.player != null && att.player.getUniqueId().equals(victim.getUniqueId())) {
            if (isExplosion(e.getCause())) { e.setCancelled(true); return; } // eigene Explosionen schaden nicht
            att = new Attacker(null, att.projectile, false, false, "selbst");
        }
        var inst = vap.bout() == null ? null : vap.bout().instance();
        if (inst != null && (inst.shielded(victim) || att.player != null && inst.resting(att.player))) { e.setCancelled(true); return; }
        if (att.player != null) {
            ArenaPlayer aap = match.player(att.player);
            boolean allowed = aap != null && match.context().isEnemy(att.player, victim)
                    && (match.isFighting(att.player) || att.projectile != null || att.ability || att.summon)
                    && (match.isSandbox() || aap.bout() == vap.bout());
            if (!allowed) { e.setCancelled(true); return; }
        }
        String reason = att.reason;
        if (att.player == null && att.bot == null && isRingDamage(match, vap, victim, e.getCause())) {
            reason = "feuerring";
            if (manager.admin().ringPaused()) { e.setCancelled(true); return; } // Admin: Feuerring pausiert
        }
        boolean mace = att.player != null && att.projectile == null && !att.ability
                && att.player.getInventory().getItemInMainHand().getType() == org.bukkit.Material.MACE;
        // Streitkolben: Fall-Schmetterschlag deckeln (mit Windkugeln sonst ein Schlag = ein Kill)
        if (mace && e.getDamage() > MACE_SOFT_CAP)
            e.setDamage(MACE_SOFT_CAP + (e.getDamage() - MACE_SOFT_CAP) * 0.5);
        // mit dem Schild geblockt: kein Schaden, keine Treffer-Effekte – der Schild verliert Haltbarkeit
        if (isBlocked(e)) {
            double raw = e.getDamage();
            ArenaPlayer aap = att.player == null ? null : match.player(att.player);
            if (aap != null && !att.ability && !att.summon) raw *= Math.max(0, 1 + aap.stats().get(StatType.DAMAGE)
                    + aap.stats().get(att.projectile != null ? StatType.PROJECTILE_DAMAGE : StatType.MELEE_DAMAGE));
            boolean melee = att.projectile == null && !att.ability;
            LivingEntity by = att.player != null ? att.player : att.bot != null ? att.bot.entity() : null;
            shield.blocked(match, vap, victim, by, raw, melee, mace);
            return;
        }
        DamageInfo info = new DamageInfo(att.player, victim, att.projectile, e.getDamage(), att.ability, att.summon,
                false, reason);
        if (!process(match, info)) {
            e.setCancelled(true);
            return;
        }
        applyFinal(match, e, info);
        // Dornen gegen Trainingsgegner im Nahkampf
        if (att.bot != null && att.projectile == null && !e.isCancelled() && match.isFighting(victim)) {
            double thorns = vap.stats().get(StatType.THORNS);
            double dealt = Math.max(0, e.getFinalDamage());
            LivingEntity botEntity = att.bot.entity();
            if (thorns > 0 && dealt > 0) {
                match.resources().schedule(() -> dealAbility(match, victim, botEntity, thorns * dealt, true, "dornen"), 1, 0);
            }
        }
    }

    /** Schaden ohne Quelle außerhalb des Feuerrings = Ring-Schaden des Arena-Pakets. */
    private static boolean isRingDamage(Match match, ArenaPlayer vap, Player victim, DamageCause cause) {
        if (cause == DamageCause.WORLD_BORDER) return true;
        if (cause != DamageCause.CUSTOM && cause != DamageCause.FIRE && cause != DamageCause.FIRE_TICK && cause != DamageCause.KILL) return false;
        if (vap.bout() == null || vap.bout().instance() == null) return false;
        try { return !vap.bout().instance().insideRing(victim.getLocation()); } catch (Exception ex) { return false; }
    }

    private void handleEntity(Match match, EntityDamageEvent e, LivingEntity victim) {
        UUID owner = match.resources().ownerOf(victim);
        TrainingBot victimBot = match.training().get(victim);
        Attacker att = resolve(match, e);
        if (att.bot != null) {
            // Bot gegen Bot / Beschwörung
            if (!match.training().validTarget(att.bot, victim)) e.setCancelled(true);
            return;
        }
        if (att.player == null) {
            if (victimBot != null && victimBot.dummy() && e.getFinalDamage() >= victim.getHealth()) {
                e.setCancelled(true);
                match.training().resetDummy(victimBot);
            }
            return; // Umwelt: normal
        }
        ArenaPlayer aap = match.player(att.player);
        if (aap == null) { e.setCancelled(true); return; }
        if (victimBot != null && !match.training().canHit(aap, victimBot)) { e.setCancelled(true); return; }
        if (owner != null) {
            Player ownerP = org.bukkit.Bukkit.getPlayer(owner);
            if (owner.equals(att.player.getUniqueId()) || ownerP == null || !match.context().isEnemy(att.player, ownerP)) {
                e.setCancelled(true);
                return;
            }
        }
        if (!match.isFighting(att.player) && att.projectile == null && !att.ability && !att.summon) {
            e.setCancelled(true);
            return;
        }
        DamageInfo info = new DamageInfo(att.player, victim, att.projectile, e.getDamage(), att.ability, att.summon,
                false, att.reason);
        if (!process(match, info)) {
            e.setCancelled(true);
            return;
        }
        applyFinal(match, e, info);
    }

    // ------------------------------------------------------------------ Kern

    /** Schritte 3–7. false = Treffer abgebrochen. */
    private boolean process(Match match, DamageInfo info) {
        Player victimP = info.victimPlayer();
        ArenaPlayer vap = victimP == null ? null : match.player(victimP);
        ArenaPlayer aap = info.attacker() == null ? null : match.player(info.attacker());

        // 3. Ausweichen
        if (vap != null) {
            double dodge = Math.min(0.5, vap.stats().get(StatType.DODGE_CHANCE));
            if (dodge > 0 && match.random().nextDouble() < dodge) {
                info.setCancelled(true);
                match.context().actionBar(victimP, "<aqua><bold>Ausgewichen!");
                if (info.attacker() != null) match.context().actionBar(info.attacker(), "<gray>" + victimP.getName() + " ist <aqua>ausgewichen<gray>!");
                victimP.getWorld().spawnParticle(Particle.CLOUD, victimP.getLocation().add(0, 1, 0), 8, 0.3, 0.5, 0.3, 0.02);
                victimP.getWorld().playSound(victimP.getLocation(), Sound.ENTITY_BREEZE_JUMP, 0.8f, 1.6f);
                return false;
            }
        }
        // 4. Angreifer-Werte
        if (aap != null) {
            var s = aap.stats();
            double mult = 1 + s.get(StatType.DAMAGE);
            if (!info.isAbility() && !info.isSummon()) {
                mult += info.isProjectile() ? s.get(StatType.PROJECTILE_DAMAGE) : s.get(StatType.MELEE_DAMAGE);
            }
            info.multiplyDamage(Math.max(0, mult));
            // Schlag-Cooldown: halb aufgeladene Schläge machen weniger Bonusschaden und lösen keine Treffer-Effekte aus
            double charge = info.isMelee() && info.attacker() != null ? charge(info.attacker()) : 1;
            if (!info.isAbility()) {
                info.addDamage(s.get(StatType.FLAT_DAMAGE) * charge * charge);
                double crit = s.get(StatType.CRIT_CHANCE);
                if (charge >= 0.9 && crit > 0 && match.random().nextDouble() < crit) {
                    info.multiplyDamage(Math.max(1, 1.5 + s.get(StatType.CRIT_DAMAGE)));
                    info.setCritical(true);
                    info.victim().getWorld().spawnParticle(Particle.ENCHANTED_HIT, info.victim().getLocation().add(0, 1.2, 0), 15, 0.3, 0.4, 0.3, 0.2);
                    info.victim().getWorld().playSound(info.victim().getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 1.1f);
                }
                // 5. onAttack
                if (charge >= 0.85 && (match.isFighting(info.attacker()) || match.isSandbox())) match.hooks().attack(aap, info);
            }
        }
        if (info.isCancelled()) return false;
        // 6. onDamaged
        if (vap != null) match.hooks().damaged(vap, info);
        if (info.isCancelled()) return false;
        // Arena-Laune „Blutmond“: +25 % Schaden für alle
        if (aap != null && aap.bout() != null && aap.bout().instance() != null && aap.bout().instance().hasFlag("blutmond")) {
            info.multiplyDamage(1.25);
        }
        // Albtraum-Jahrmarkt: Totenkopf auf dem Glücksrad
        if (aap != null && aap.bout() != null && aap.bout().instance() != null && aap.bout().instance().hasFlag("totenkopf")) info.multiplyDamage(2);
        // Blutmond-Kathedrale: wer im Mondlicht steht, teilt mehr aus und steckt mehr ein
        if (aap != null && aap.bout() != null && aap.bout().instance() != null && aap.bout().instance().hasFlag("mondlicht:" + aap.uuid())) info.multiplyDamage(1.25);
        if (aap != null && vap != null && vap.bout() != null && vap.bout().instance() != null && vap.bout().instance().hasFlag("mondlicht:" + vap.uuid())) info.multiplyDamage(1.25);
        // 7. Reduktion
        if (vap != null && !info.isTrueDamage()) {
            info.multiplyDamage(1 - Math.min(0.75, vap.stats().get(StatType.DAMAGE_REDUCTION)));
        }
        // Allgemeiner Schadensfaktor gegen Spieler (längere Kämpfe) – der Feuerring bleibt unverändert
        if (vap != null && !"feuerring".equals(info.reason())) info.multiplyDamage(manager.config().damageTaken);
        return !info.isCancelled();
    }

    /** Schritte 8–10. */
    private void applyFinal(Match match, EntityDamageEvent e, DamageInfo info) {
        if (info.isCancelled()) { e.setCancelled(true); return; }
        if (e instanceof EntityDamageByEntityEvent ee && ee.isCritical()) info.setCritical(true);
        e.setDamage(info.damage());
        double finalDamage = Math.max(0, e.getFinalDamage());
        LivingEntity victim = info.victim();
        double before = victim.getHealth();
        double dealt = Math.min(finalDamage, before);
        ArenaPlayer aap = info.attacker() == null ? null : match.player(info.attacker());
        Player victimP = info.victimPlayer();
        ArenaPlayer vap = victimP == null ? null : match.player(victimP);

        if (vap != null) {
            if (aap != null) match.tracker().recordHit(vap, aap, dealt);
            else vap.addDamageTaken(dealt);
            if (finalDamage >= before) {
                e.setCancelled(true);
                boolean saved = match.hooks().lethal(vap, info) || vap.bout() != null && vap.bout().instance() != null && vap.bout().instance().rescue(victimP);
                if (saved && !victimP.isDead()) {
                    if (victimP.getHealth() < 1 || Math.abs(victimP.getHealth() - before) < 1e-9) victimP.setHealth(Math.max(1, Math.min(1, StatApplier.maxHealth(victimP))));
                    victimP.playHurtAnimation(0);
                    victimP.getWorld().playSound(victimP.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1f);
                    postEffects(match, info, aap, vap, dealt, true);
                } else {
                    postEffects(match, info, aap, vap, dealt, false);
                    match.tracker().eliminate(vap, info.attacker(), info, "feuerring".equals(info.reason()) ? "wurde vom Feuerring verschlungen"
                            : "trainingsgegner".equals(info.reason()) ? "wurde von einem Trainingsgegner besiegt" : deathText(e.getCause()));
                }
                return;
            }
        } else if (aap != null) {
            aap.addDamageDealt(dealt);
            TrainingBot bot = match.training().get(victim);
            if (bot != null) {
                match.training().recordHit(bot, aap, dealt, info.isCritical());
                if (bot.dummy() && finalDamage >= before) {
                    e.setCancelled(true);
                    match.training().resetDummy(bot);
                }
            }
        }
        postEffects(match, info, aap, vap, dealt, true);
    }

    /** 10. Lebensraub und Dornen. */
    private void postEffects(Match match, DamageInfo info, ArenaPlayer aap, ArenaPlayer vap, double dealt, boolean victimAlive) {
        if (aap == null || dealt <= 0) return;
        Player attacker = info.attacker();
        if (attacker != null) match.hud().damageNumber(attacker, info.victim(), dealt, info.isCritical());
        if (!info.reason().startsWith("dornen")) {
            double ls = aap.stats().get(StatType.LIFESTEAL);
            if (aap.bout() != null && aap.bout().instance() != null && aap.bout().instance().hasFlag("blutmond")) ls += 0.15;
            if (ls > 0 && attacker != null && attacker.isOnline()) match.context().heal(attacker, ls * dealt);
        }
        if (vap != null && victimAlive && info.isMelee() && attacker != null) {
            double thorns = vap.stats().get(StatType.THORNS);
            Player victimP = info.victimPlayer();
            if (thorns > 0 && victimP != null) {
                double amount = thorns * dealt;
                match.resources().schedule(() -> {
                    if (match.isFighting(attacker) && (match.isFighting(victimP) || match.isSandbox())) {
                        dealAbility(match, victimP, attacker, amount, true, "dornen");
                    }
                }, 1, 0);
            }
        }
    }

    // ------------------------------------------------------------------ Fähigkeits-Schaden

    /** GameContext#dealDamage: Pipeline ohne onAttack des Angreifers, inkl. Tod/Kill-Zuschreibung. */
    public void dealAbility(Match match, Player source, LivingEntity victim, double amount, boolean trueDamage, String reason) {
        if (match == null || match.finished() || source == null || victim == null || victim.isDead() || amount <= 0) return;
        if (!match.isCombatPhase()) return;
        ArenaPlayer sap = match.player(source);
        if (sap == null) return;
        if (victim instanceof Player vp) {
            if (vp.getUniqueId().equals(source.getUniqueId())) return;
            if (!match.isFighting(vp) || !match.context().isEnemy(source, vp)) return;
            ArenaPlayer vap = match.player(vp);
            if (!match.isSandbox() && vap.bout() != sap.bout()) return;
        } else {
            UUID owner = match.resources().ownerOf(victim);
            if (owner != null) {
                Player ownerP = org.bukkit.Bukkit.getPlayer(owner);
                if (owner.equals(source.getUniqueId()) || ownerP == null || !match.context().isEnemy(source, ownerP)) return;
            }
            TrainingBot bot = match.training().get(victim);
            if (bot != null && !match.training().canHit(sap, bot)) return;
        }
        DamageInfo info = new DamageInfo(source, victim, null, amount, true, false, trueDamage,
                reason == null ? "fähigkeit" : reason);
        if (!process(match, info)) return;

        DamageInfo prevInfo = pendingAbility;
        Entity prevVictim = pendingVictim;
        pendingAbility = info;
        pendingVictim = victim;
        int noDamage = victim.getNoDamageTicks();
        double lastDamage = victim.getLastDamage();
        victim.setNoDamageTicks(0);
        try {
            DamageSource ds = DamageSource.builder(DamageType.MOB_ATTACK_NO_AGGRO)
                    .withCausingEntity(source).withDirectEntity(source).build();
            victim.damage(Math.max(0.0001, info.damage()), ds);
        } catch (Exception ex) {
            manager.plugin().getLogger().warning("Fähigkeits-Schaden fehlgeschlagen: " + ex);
        } finally {
            pendingAbility = prevInfo;
            pendingVictim = prevVictim;
            if (!victim.isDead()) {
                victim.setNoDamageTicks(noDamage);
                victim.setLastDamage(lastDamage);
            }
        }
    }

    // ------------------------------------------------------------------ Angreifer

    private Attacker resolve(Match match, EntityDamageEvent e) {
        DamageCause cause = e.getCause();
        String env = cause.name();
        if (e instanceof EntityDamageByEntityEvent ee) {
            Entity d = ee.getDamager();
            if (cause == DamageCause.THORNS && d instanceof Player p) return new Attacker(p, null, false, true, "dornen:vanilla");
            if (d instanceof Player p) {
                if (isExplosion(cause)) return new Attacker(p, null, false, true, "explosion");
                return new Attacker(p, null, false, false, "nahkampf");
            }
            if (d instanceof Projectile pr) {
                ProjectileSource shooter = pr.getShooter();
                if (shooter instanceof Player p) return new Attacker(p, pr, false, false, "projektil");
                if (shooter instanceof Entity se) {
                    TrainingBot bot = match.training().get(se);
                    if (bot != null) return new Attacker(null, pr, false, false, "trainingsgegner", bot);
                    Player owner = ownerOf(match, se);
                    if (owner != null) return new Attacker(owner, pr, true, false, "beschwörung");
                }
                return new Attacker(null, pr, false, false, env);
            }
            if (d instanceof TNTPrimed tnt) {
                Entity src = tnt.getSource();
                if (src instanceof Player p) return new Attacker(p, null, false, true, "tnt");
                Player owner = ownerOf(match, src);
                if (owner != null) return new Attacker(owner, null, true, true, "tnt");
                Player tntOwner = ownerOf(match, tnt);
                if (tntOwner != null) return new Attacker(tntOwner, null, false, true, "tnt");
            }
            TrainingBot dBot = match.training().get(d);
            if (dBot != null) return new Attacker(null, null, false, false, "trainingsgegner", dBot);
            if (d instanceof EvokerFangs fangs && fangs.getOwner() instanceof Player p) return new Attacker(p, null, false, true, "fangzähne");
            Player owner = ownerOf(match, d);
            if (owner != null) return new Attacker(owner, null, true, false, "beschwörung");
        }
        try {
            Entity causing = e.getDamageSource().getCausingEntity();
            if (causing instanceof Player p) return new Attacker(p, null, false, true, "fähigkeit:" + cause.name().toLowerCase());
            Player owner = ownerOf(match, causing);
            if (owner != null) return new Attacker(owner, null, true, true, "beschwörung");
        } catch (Exception ignored) {}
        return new Attacker(null, null, false, false, env);
    }

    private static Player ownerOf(Match match, Entity entity) {
        if (entity == null) return null;
        UUID owner = match.resources().ownerOf(entity);
        return owner == null ? null : org.bukkit.Bukkit.getPlayer(owner);
    }

    private static boolean isExplosion(DamageCause cause) {
        return cause == DamageCause.ENTITY_EXPLOSION || cause == DamageCause.BLOCK_EXPLOSION;
    }

    private static String deathText(DamageCause cause) {
        return switch (cause) {
            case FALL -> "ist zu tief gefallen";
            case LAVA -> "ist in der Lava verglüht";
            case FIRE, FIRE_TICK, HOT_FLOOR, CAMPFIRE -> "ist verbrannt";
            case WORLD_BORDER, CUSTOM -> "wurde vom Feuerring verschlungen";
            case VOID -> "ist ins Nichts gestürzt";
            case DROWNING -> "ist ertrunken";
            case ENTITY_EXPLOSION, BLOCK_EXPLOSION -> "wurde in die Luft gesprengt";
            case POISON, MAGIC, WITHER -> "ist der Magie erlegen";
            default -> "ist ausgeschieden";
        };
    }
}
