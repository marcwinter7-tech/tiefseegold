package de.marc.arena.game.match;

import de.marc.arena.api.ArenaInstance;
import de.marc.arena.game.GameConfig;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Husk;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Stray;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Trainingsgegner (KI-Mobs) für das Solo-Training und das Admin-Menü.
 * Runden-Gegner gehören zu einer KI-Seite und einem Bout; frei gespawnte Gegner (side == null)
 * sind Feinde aller Spieler und zählen für kein Rundenende.
 */
public final class TrainingManager {

    private static final String[] NAMES = {"Bruno", "Kalle", "Greta", "Udo", "Heidi", "Otto", "Frieda", "Bernd", "Ilse", "Rudi", "Hanne", "Jupp"};
    private static final Material[][] ARMOR = {
            {Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS},
            {Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS},
            {Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS},
            {Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS},
            {Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS},
    };
    private static final Material[] SWORDS = {Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD};

    private final Match match;
    private final GameConfig cfg;
    private final Map<UUID, TrainingBot> bots = new HashMap<>();
    private int nameIndex;

    TrainingManager(Match match) {
        this.match = match;
        this.cfg = match.config();
    }

    public TrainingBot get(Entity e) { return e == null ? null : bots.get(e.getUniqueId()); }
    public boolean isBot(Entity e) { return get(e) != null; }
    public Collection<TrainingBot> all() { return bots.values(); }

    /** Kennungen aller Trainingsgegner einer Seite (für die Namensschilder in der Seitenleiste). */
    public java.util.List<String> entityIds(Side side) {
        java.util.List<String> ids = new ArrayList<>();
        for (TrainingBot b : bots.values()) if (b.side == side) ids.add(b.entity.getUniqueId().toString());
        return ids;
    }

    /** Anzahl Gegner pro KI-Seite für eine Runde. */
    public int botCount(int round, int humans) {
        int base = round >= cfg.trainingSecondBotRound ? cfg.trainingBotsLate : cfg.trainingBotsEarly;
        return Math.max(1, Math.min(6, base + Math.max(0, humans - 1)));
    }

    // ------------------------------------------------------------------ Spawnen

    public void spawnRound(Bout bout, Side side, List<Location> spawns, int count, int round) {
        int tier = Math.min(4, (round - 1) / 3);
        double hp = Math.min(cfg.trainingHealthMax, cfg.trainingHealthBase + cfg.trainingHealthPerRound * (round - 1));
        for (int i = 0; i < count; i++) {
            Location loc = spawns.isEmpty() ? bout.instance().center().clone().add(0, 1, 0) : spawns.get(i % spawns.size());
            boolean ranged = match.random().nextDouble() < cfg.trainingBowShare;
            TrainingBot bot = spawn(loc, side, bout, false, tier, hp, ranged, round, false);
            if (bot != null) bout.bots(side).add(bot.entity);
        }
    }

    /** Admin: frei spawnen. tier 1..3. */
    public TrainingBot spawnFree(Location loc, boolean dummy, int tier) {
        int armor = tier <= 1 ? 0 : tier == 2 ? 2 : 4;
        double hp = dummy ? 100 : 20 + 20 * (tier - 1);
        boolean ranged = !dummy && match.random().nextDouble() < cfg.trainingBowShare;
        return spawn(loc, null, null, dummy, armor, hp, ranged, tier * 4, true);
    }

    private TrainingBot spawn(Location loc, Side side, Bout bout, boolean dummy, int tier, double hp, boolean ranged, int powerLevel, boolean aware) {
        Class<? extends Mob> type = ranged
                ? (match.random().nextBoolean() ? Skeleton.class : Stray.class)
                : (match.random().nextBoolean() ? Zombie.class : Husk.class);
        String base = dummy ? "Schlagpuppe" : "Trainingsgegner " + NAMES[nameIndex++ % NAMES.length];
        String color = side == null ? "<gray>" : side.color().tag();
        Mob mob;
        try {
            mob = loc.getWorld().spawn(loc, type, m -> {
                m.setPersistent(false);
                m.setRemoveWhenFarAway(false);
                m.setCanPickupItems(false);
                m.setCustomNameVisible(true);
                m.customName(Text.mm(color + base));
                if (m instanceof Zombie z) {
                    z.setShouldBurnInDay(false);
                    z.setBaby(false);
                }
                if (m instanceof AbstractSkeleton s) s.setShouldBurnInDay(false);
                setBase(m, Attribute.MAX_HEALTH, hp);
                setBase(m, Attribute.FOLLOW_RANGE, 48);
                setBase(m, Attribute.SPAWN_REINFORCEMENTS, 0);
                AttributeInstance speed = m.getAttribute(Attribute.MOVEMENT_SPEED);
                if (speed != null) speed.setBaseValue(speed.getBaseValue() * (dummy ? 0 : 1.12));
                m.setHealth(hp);
                equip(m, tier, ranged, powerLevel, dummy);
                if (dummy) m.setAI(false);
                else m.setAware(aware);
            });
        } catch (Exception e) {
            match.plugin().getLogger().warning("Trainingsgegner konnte nicht erscheinen: " + e);
            return null;
        }
        TrainingBot bot = new TrainingBot(mob, side, bout, dummy, tier, base);
        bots.put(mob.getUniqueId(), bot);
        updateName(bot);
        loc.getWorld().spawnParticle(Particle.CLOUD, loc.clone().add(0, 1, 0), 15, 0.3, 0.6, 0.3, 0.02);
        return bot;
    }

    private static void setBase(LivingEntity e, Attribute a, double value) {
        AttributeInstance inst = e.getAttribute(a);
        if (inst != null) inst.setBaseValue(value);
    }

    private static void equip(Mob m, int tier, boolean ranged, int powerLevel, boolean dummy) {
        EntityEquipment eq = m.getEquipment();
        if (eq == null) return;
        Material[] set = ARMOR[Math.max(0, Math.min(4, tier))];
        eq.setHelmet(new ItemStack(set[0]));
        eq.setChestplate(new ItemStack(set[1]));
        eq.setLeggings(new ItemStack(set[2]));
        eq.setBoots(new ItemStack(set[3]));
        if (dummy) {
            eq.setItemInMainHand(null);
        } else if (ranged) {
            ItemStack bow = new ItemStack(Material.BOW);
            int power = Math.min(5, powerLevel / 2);
            if (power > 0) {
                ItemMeta meta = bow.getItemMeta();
                meta.addEnchant(Enchantment.POWER, power, true);
                bow.setItemMeta(meta);
            }
            eq.setItemInMainHand(bow);
        } else {
            eq.setItemInMainHand(new ItemStack(SWORDS[Math.max(0, Math.min(4, tier))]));
        }
        eq.setHelmetDropChance(0);
        eq.setChestplateDropChance(0);
        eq.setLeggingsDropChance(0);
        eq.setBootsDropChance(0);
        eq.setItemInMainHandDropChance(0);
        eq.setItemInOffHandDropChance(0);
    }

    /** Beim Kampfbeginn aufwecken. */
    public void activateRound() {
        for (TrainingBot b : bots.values()) {
            if (b.side != null && !b.dummy && b.alive()) {
                b.entity.setAware(true);
                retarget(b);
            }
        }
    }

    // ------------------------------------------------------------------ Freund/Feind

    /** Ist der Bot ein Feind dieses Spielers? */
    public boolean isEnemy(ArenaPlayer ap, TrainingBot b) {
        return ap != null && b != null && (b.side == null || b.side != ap.side());
    }

    /** Darf der Spieler den Bot angreifen (Feind, gleiche Arena)? */
    public boolean canHit(ArenaPlayer ap, TrainingBot b) {
        if (!isEnemy(ap, b) || !b.alive()) return false;
        return b.bout == null || match.isSandbox() || ap.bout() == b.bout;
    }

    /** Lebende, angreifbare Bots für einen Spieler. */
    public List<LivingEntity> enemyBotsOf(Player p) {
        List<LivingEntity> list = new ArrayList<>();
        ArenaPlayer ap = match.player(p);
        if (ap == null) return list;
        for (TrainingBot b : bots.values()) {
            if (canHit(ap, b) && b.entity.getWorld().equals(p.getWorld())) list.add(b.entity);
        }
        return list;
    }

    /** Darf ein Bot dieses Ziel angreifen? */
    public boolean validTarget(TrainingBot b, Entity target) {
        if (b == null || target == null || b.dummy || !target.isValid()) return false;
        if (target instanceof Player p) {
            ArenaPlayer ap = match.player(p);
            if (ap == null || !match.isFighting(p)) return false;
            if (b.side != null && ap.side() == b.side) return false;
            return b.bout == null || match.isSandbox() || ap.bout() == b.bout;
        }
        TrainingBot other = get(target);
        if (other != null) {
            return other.side != null && b.side != null && other.side != b.side && other.bout == b.bout && other.alive();
        }
        UUID owner = match.resources().ownerOf(target);
        if (owner != null) {
            ArenaPlayer oap = match.player(owner);
            return oap != null && (b.side == null || oap.side() != b.side);
        }
        return false;
    }

    private void retarget(TrainingBot b) {
        if (b.dummy || !b.alive()) return;
        if (b.entity.getTarget() != null && validTarget(b, b.entity.getTarget())) return;
        LivingEntity best = null;
        double bestSq = 48 * 48;
        Location from = b.entity.getLocation();
        List<LivingEntity> candidates = new ArrayList<>();
        for (ArenaPlayer ap : match.players()) {
            Player p = ap.player();
            if (p != null) candidates.add(p);
        }
        for (TrainingBot o : bots.values()) if (o != b) candidates.add(o.entity);
        for (Entity e : match.resources().summons()) if (e instanceof LivingEntity le) candidates.add(le);
        for (LivingEntity c : candidates) {
            if (!c.getWorld().equals(from.getWorld()) || !validTarget(b, c)) continue;
            double d = c.getLocation().distanceSquared(from);
            if (d < bestSq) { bestSq = d; best = c; }
        }
        b.entity.setTarget(best);
    }

    // ------------------------------------------------------------------ Takt

    public void tick(long tick) {
        if (bots.isEmpty()) return;
        boolean combat = match.phase() == Phase.COMBAT || match.isSandbox();
        for (TrainingBot b : new ArrayList<>(bots.values())) {
            if (!b.entity.isValid()) {
                if (!b.entity.isDead()) { // entladen/entfernt
                    bots.remove(b.entity.getUniqueId());
                    if (b.bout != null) {
                        if (b.side != null) b.bout.bots(b.side).remove(b.entity);
                        match.checkBout(b.bout);
                    }
                }
                continue;
            }
            if (tick % 10 == 0) {
                updateName(b);
                if (combat) retarget(b);
            }
            if (tick % 5 == 0) {
                ArenaInstance inst = instanceOf(b);
                if (inst != null) {
                    double voidY;
                    try { voidY = inst.voidY(); } catch (Exception e) { voidY = inst.center().getY() - 25; }
                    if (b.entity.getLocation().getY() < voidY) {
                        if (b.dummy) b.entity.teleport(inst.center().clone().add(0, 2, 0));
                        else b.entity.setHealth(0);
                        continue;
                    }
                }
            }
            if (tick % 20 == 0) {
                if (b.dummy && Bukkit.getCurrentTick() - b.lastHitTick > 60) {
                    AttributeInstance max = b.entity.getAttribute(Attribute.MAX_HEALTH);
                    if (max != null) b.entity.setHealth(max.getValue());
                }
                if (b.side != null && match.phase() == Phase.COMBAT && !match.manager().admin().ringPaused()) {
                    ArenaInstance inst = b.bout == null ? null : b.bout.instance();
                    try {
                        if (inst != null && !inst.insideRing(b.entity.getLocation())) {
                            double dmg = match.combatTick() > 20 * 90 ? 4 : match.combatTick() > 20 * 60 ? 2 : 1;
                            b.entity.setFireTicks(30);
                            b.entity.damage(dmg);
                        }
                    } catch (Exception ignored) {}
                }
            }
        }
    }

    private ArenaInstance instanceOf(TrainingBot b) {
        if (b.bout != null && b.bout.instance() != null) return b.bout.instance();
        try { return match.arenas().instanceAt(b.entity.getLocation()); } catch (Exception e) { return null; }
    }

    private void updateName(TrainingBot b) {
        String color = b.side == null ? "<gray>" : b.side.color().tag();
        String extra;
        if (b.dummy) {
            int now = Bukkit.getCurrentTick();
            double secs = Math.max(1, (now - b.windowStart) / 20.0);
            double dps = now - b.lastHitTick > 60 ? 0 : b.windowDamage / secs;
            extra = " <dark_gray>· <yellow>" + Text.num(dps) + " DPS";
        } else {
            extra = " <red>" + Math.round(b.entity.getHealth()) + "❤";
        }
        b.entity.customName(Text.mm(color + b.baseName + extra));
    }

    // ------------------------------------------------------------------ Treffer / Tod

    public void recordHit(TrainingBot b, ArenaPlayer attacker, double dealt, boolean critical) {
        int now = Bukkit.getCurrentTick();
        if (attacker != null) {
            b.damagers.put(attacker.uuid(), now);
            b.lastAttacker = attacker.uuid();
            b.lastAttackTick = now;
        }
        if (b.dummy) {
            if (now - b.lastHitTick > 60) { b.windowDamage = 0; b.windowStart = now; }
            b.windowDamage += dealt;
            b.lastHitTick = now;
            Player p = attacker == null ? null : attacker.player();
            if (p != null) {
                double secs = Math.max(1, (now - b.windowStart) / 20.0);
                match.context().actionBar(p, ("<gray>Schlagpuppe: <white>" + Text.num(dealt) + (critical ? " <gold>KRIT" : "")
                        + " <dark_gray>· <yellow>" + Text.num(b.windowDamage / secs) + " DPS <dark_gray>· <gray>Summe " + Text.num(b.windowDamage)));
            }
            updateName(b);
        }
    }

    /** Schlagpuppe würde sterben: zurücksetzen. */
    public void resetDummy(TrainingBot b) {
        AttributeInstance max = b.entity.getAttribute(Attribute.MAX_HEALTH);
        b.entity.setHealth(max == null ? 20 : max.getValue());
        b.entity.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, b.entity.getLocation().add(0, 1, 0), 15, 0.4, 0.6, 0.4, 0);
    }

    /**
     * Bot ist gestorben: Kill-Gold, Assists, Statistik. onKill/onAssist der Mutationen erwarten einen
     * Player und werden für Trainingsgegner NICHT aufgerufen.
     */
    public void handleDeath(LivingEntity entity) {
        TrainingBot b = bots.remove(entity.getUniqueId());
        if (b == null) return;
        if (b.bout != null && b.side != null) b.bout.bots(b.side).remove(b.entity);
        int now = Bukkit.getCurrentTick();
        ArenaPlayer killer = null;
        if (b.lastAttacker != null && now - b.lastAttackTick <= cfg.killCreditSeconds * 20) killer = match.player(b.lastAttacker);
        String name = (b.side == null ? "<gray>" : b.side.color().tag()) + b.baseName;
        entity.getWorld().spawnParticle(Particle.SOUL, entity.getLocation().add(0, 1, 0), 20, 0.3, 0.6, 0.3, 0.04);
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 1f, 0.7f);
        if (killer != null) {
            killer.addKill();
            int got = match.context().giveGold(killer, cfg.killGold, "Kill", true);
            Player kp = killer.player();
            if (kp != null) {
                kp.playSound(kp.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 1f, 0.8f);
                if (!b.dummy) match.hud().killTitle(kp, name, got);
            }
            for (Map.Entry<UUID, Integer> e : b.damagers.entrySet()) {
                if (now - e.getValue() > cfg.assistSeconds * 20) continue;
                ArenaPlayer a = match.player(e.getKey());
                if (a == null || a == killer) continue;
                a.addAssist();
                match.context().giveGold(a, cfg.assistGold, "Assist", true);
            }
        }
        if (!b.dummy) {
            String msg = killer == null ? "<dark_red>☠ " + name + " <gray>ist ausgeschieden."
                    : "<dark_red>☠ " + killer.side().color().tag() + killer.name() + " " + CombatTracker.weaponTag(killer, killer.player(), null) + " " + name;
            for (ArenaPlayer ap : match.players()) {
                Player p = ap.player();
                if (p != null && (b.bout == null || ap.bout() == b.bout)) de.marc.arena.game.util.Chat.send(p, Text.msg(msg));
            }
        }
        if (b.bout != null) match.plugin().getServer().getScheduler().runTask(match.plugin(), () -> match.checkBout(b.bout));
    }

    /** Summe der Lebensanteile der Bots einer Seite (für das Zeitlimit). */
    public double healthScore(Bout bout, Side side) {
        double score = 0;
        for (LivingEntity e : bout.aliveBots(side)) {
            AttributeInstance max = e.getAttribute(Attribute.MAX_HEALTH);
            score += e.getHealth() / (max == null ? 20 : Math.max(1, max.getValue()));
        }
        return score;
    }

    /** Am Rundenende: alle Runden-Bots (und im Match auch freie) entfernen. */
    public void clearRound() {
        for (TrainingBot b : new ArrayList<>(bots.values())) {
            if (match.isSandbox() && b.side == null) continue;
            remove(b);
        }
    }

    public int clearAll() {
        int n = bots.size();
        for (TrainingBot b : new ArrayList<>(bots.values())) remove(b);
        return n;
    }

    private void remove(TrainingBot b) {
        bots.remove(b.entity.getUniqueId());
        if (b.bout != null && b.side != null) b.bout.bots(b.side).remove(b.entity);
        if (b.entity.isValid()) b.entity.remove();
    }
}
