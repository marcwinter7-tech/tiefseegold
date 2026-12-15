package de.marc.arena.mutation.core;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.Rarity;
import de.marc.arena.api.StatType;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

/**
 * Gemeinsame Basisklasse aller Mutationen dieses Pakets.
 *
 * <p>Bietet kurze Helfer für Werte, Schaden, Heilung, Timer, Gegnerlisten sowie zwei Dinge, die am
 * Rundenende automatisch aufgeräumt werden: {@linkplain #placeTemp temporäre Blöcke} und
 * {@linkplain #tempAttribute temporäre Attribut-Modifikatoren} (auch an Gegnern).</p>
 *
 * <p>WICHTIG: Konstruktoren dürfen nur Metadaten setzen (keine Sound/Particle/Attribute-Konstanten
 * anfassen), damit der Katalog ohne Server erzeugt werden kann.</p>
 */
public abstract class ArenaMutation extends Mutation {

    private record TempMod(LivingEntity entity, Attribute attribute, NamespacedKey key) {}

    private final Map<Block, BlockData> tempBlocks = new LinkedHashMap<>();
    private final List<TempMod> tempMods = new ArrayList<>();
    private int tempCounter;
    private final java.util.Set<String> toggles = new java.util.HashSet<>();

    protected ArenaMutation(String id, String name, Rarity rarity, Material icon, String description,
                            MutationKind kind, int cooldownSeconds, String... tags) {
        super(id, name, rarity, icon, description, kind, cooldownSeconds, tags);
    }

    /** Passive Mutation. */
    protected ArenaMutation(String id, String name, Rarity rarity, Material icon, String description, String... tags) {
        this(id, name, rarity, icon, description, MutationKind.PASSIVE, 0, tags);
    }

    // ------------------------------------------------------------------ Lebenszyklus

    @Override
    public final void onRoundEnd(boolean won) {
        restoreTempBlocks();
        clearTempAttributes();
        if (!toggles.isEmpty()) {
            for (String t : toggles) ctx.stats(owner).removeSource(source() + ":t-" + t);
            toggles.clear();
            refresh();
        }
        roundEnd(won);
    }

    /** Statt onRoundEnd überschreiben (Aufräumen von Blöcken/Attributen passiert automatisch davor). */
    protected void roundEnd(boolean won) {}

    @Override
    public void onRemove() {
        restoreTempBlocks();
        clearTempAttributes();
        if (ctx != null && owner != null) {
            ctx.stats(owner).removeSourcePrefix(source() + ":");
            ctx.refreshStats(owner);
        }
    }

    // ------------------------------------------------------------------ Werte

    /** Dauerhafter Wert (in onAcquire benutzen). */
    protected final void stat(StatType type, double value) {
        ctx.stats(owner).add(source(), type, value);
    }

    /** Zeitlich begrenzter Wert. Frischt Attribute sofort und nach Ablauf auf. */
    protected final void buff(StatType type, double value, long ticks) {
        buff("buff", type, value, ticks);
    }

    /** Zeitlich begrenzter Wert mit eigener Teil-Quelle (für {@link #clearBuff}). */
    protected final void buff(String sub, StatType type, double value, long ticks) {
        ctx.stats(owner).addTimed(source() + ":" + sub, type, value, ticks);
        ctx.refreshStats(owner);
        ctx.schedule(() -> ctx.refreshStats(owner), ticks + 2, 0);
    }

    /** Dauerhafter Wert mit eigener Teil-Quelle (für Stapel, die man später wieder entfernen will). */
    protected final void subStat(String sub, StatType type, double value) {
        ctx.stats(owner).add(source() + ":" + sub, type, value);
    }

    protected final void clearBuff(String sub) {
        ctx.stats(owner).removeSource(source() + ":" + sub);
        ctx.refreshStats(owner);
    }

    protected final boolean hasBuff(String sub) {
        return ctx.stats(owner).hasSource(source() + ":" + sub);
    }

    protected final void refresh() { ctx.refreshStats(owner); }

    /**
     * Schaltet einen bedingten Wert an/aus (z. B. "unter 40 % Leben"). Wird am Rundenende
     * automatisch ausgeschaltet. Gibt true zurück, wenn sich der Zustand geändert hat.
     */
    protected final boolean toggle(String sub, boolean on, StatType type, double value) {
        return toggle(sub, on, type, value, null, 0);
    }

    protected final boolean toggle(String sub, boolean on, StatType t1, double v1, StatType t2, double v2) {
        boolean active = toggles.contains(sub);
        if (on == active) return false;
        if (on) {
            toggles.add(sub);
            subStat("t-" + sub, t1, v1);
            if (t2 != null) subStat("t-" + sub, t2, v2);
        } else {
            toggles.remove(sub);
            ctx.stats(owner).removeSource(source() + ":t-" + sub);
        }
        refresh();
        return true;
    }

    protected final boolean isToggled(String sub) { return toggles.contains(sub); }

    // ------------------------------------------------------------------ Kampf-Helfer

    protected final boolean fighting() { return ctx != null && owner != null && owner.isOnline() && ctx.isFighting(owner); }

    /** Angreifbare Ziele: gegnerische Spieler und Trainingsgegner der Arena. */
    protected final List<LivingEntity> enemies() { return ctx.enemyTargets(owner); }

    /** Nur gegnerische Spieler (für Effekte, die zwingend einen Spieler brauchen). */
    protected final List<Player> enemyPlayers() { return ctx.enemies(owner); }

    protected final List<Player> allies() { return ctx.allies(owner); }

    protected final LivingEntity nearest(double range) { return ctx.nearestEnemyTarget(owner, range); }

    /** Actionbar-Text an ein Ziel – nur wenn es ein Spieler ist (Trainingsgegner haben keine Anzeige). */
    protected final void tell(org.bukkit.entity.Entity target, String miniMessage) {
        if (target instanceof Player p) ctx.actionBar(p, miniMessage);
    }

    /** Ziel ist noch im Kampf: Spieler kämpft lebend bzw. Trainingsgegner lebt. */
    protected final boolean inFight(LivingEntity target) {
        if (target == null || !target.isValid() || target.isDead()) return false;
        return !(target instanceof Player p) || ctx.isFighting(p);
    }

    protected final Location loc() { return owner.getLocation(); }

    protected final Location eye() { return owner.getEyeLocation(); }

    protected final World world() { return owner.getWorld(); }

    /** Fähigkeitsschaden (läuft durch die Pipeline, Kill wird zugeschrieben). */
    protected final void hurt(LivingEntity victim, double amount) {
        deal(ctx, owner, victim, amount, false, name());
    }

    /** Wahrer Fähigkeitsschaden (ignoriert Schadensreduktion). */
    protected final void hurtTrue(LivingEntity victim, double amount) {
        deal(ctx, owner, victim, amount, true, name());
    }

    /**
     * Schaden über {@link de.marc.arena.api.GameContext#dealDamage}, ohne dass die Vanilla-Unverwundbarkeits-
     * Ticks des Opfers ihn verschlucken. Die Treffer-Takt-Werte (noDamageTicks, lastDamage) werden danach
     * wiederhergestellt, damit Nahkampf-Rhythmus und altes PvP unverändert bleiben.
     */
    public static void deal(de.marc.arena.api.GameContext ctx, Player source, LivingEntity victim, double amount,
                            boolean trueDamage, String reason) {
        if (amount <= 0 || victim == null || !victim.isValid() || victim.isDead()) return;
        int noDamage = victim.getNoDamageTicks();
        double lastDamage = victim.getLastDamage();
        victim.setNoDamageTicks(0);
        ctx.dealDamage(source, victim, amount, trueDamage, reason);
        if (victim.isValid() && !victim.isDead()) {
            victim.setNoDamageTicks(noDamage);
            victim.setLastDamage(lastDamage);
        }
    }

    protected final double heal(double amount) { return ctx.heal(owner, amount); }

    protected final double healthPct() { return Fx.healthPct(owner); }

    protected final double maxHealth() { return Fx.maxHealth(owner); }

    protected final void bar(String miniMessage) { ctx.actionBar(owner, miniMessage); }

    protected final ItemStack mainHand() { return owner.getInventory().getItemInMainHand(); }

    // ------------------------------------------------------------------ Timer

    protected final BukkitTask later(long ticks, Runnable task) { return ctx.schedule(task, Math.max(1, ticks), 0); }

    /**
     * Wiederholt eine Aufgabe {@code times} mal im Abstand {@code period} (erster Lauf nach {@code delay}).
     * Bricht ab, sobald der Besitzer nicht mehr kämpft (außer {@code whileDead}).
     */
    protected final void repeat(long delay, long period, int times, boolean whileDead, IntConsumer body) {
        final BukkitTask[] holder = new BukkitTask[1];
        final int[] n = {0};
        holder[0] = ctx.schedule(() -> {
            if ((!whileDead && !fighting()) || n[0] >= times) {
                if (holder[0] != null) holder[0].cancel();
                return;
            }
            body.accept(n[0]++);
            if (n[0] >= times && holder[0] != null) holder[0].cancel();
        }, Math.max(1, delay), Math.max(1, period));
    }

    protected final void repeat(long delay, long period, int times, IntConsumer body) {
        repeat(delay, period, times, false, body);
    }

    /**
     * Führt die Aufgabe aus, sobald die Kampfphase läuft (nach dem Countdown). Für onRoundStart,
     * falls der Kern den Hook schon vor dem 3-2-1 aufruft.
     */
    protected final void whenCombat(Runnable task) {
        final BukkitTask[] holder = new BukkitTask[1];
        final int[] waited = {0};
        holder[0] = ctx.schedule(() -> {
            if (ctx.isCombatPhase() && fighting()) {
                holder[0].cancel();
                task.run();
            } else if (++waited[0] > 300) {
                holder[0].cancel();
            }
        }, 1, 2);
    }

    // ------------------------------------------------------------------ Temporäre Blöcke

    /**
     * Setzt einen Block nur, wenn dort Luft (oder ersetzbares Gras o. ä.) ist, und stellt ihn nach
     * {@code ticks} (spätestens am Rundenende) wieder her. Gibt true zurück, wenn gesetzt.
     */
    protected final boolean placeTemp(Block block, Material type, long ticks) {
        return placeTemp(block, type, ticks, false);
    }

    /**
     * Wie {@link #placeTemp(Block, Material, long)}; mit {@code allowOccupied = false} werden Blöcke
     * übersprungen, in denen ein Lebewesen steht (niemand soll in einer Wand ersticken).
     */
    protected final boolean placeTemp(Block block, Material type, long ticks, boolean allowOccupied) {
        if (tempBlocks.containsKey(block)) return false;
        if (!allowOccupied) {
            org.bukkit.util.BoundingBox box = org.bukkit.util.BoundingBox.of(block);
            for (org.bukkit.entity.Entity e : block.getWorld().getNearbyEntities(box)) {
                if (e instanceof LivingEntity && e.getBoundingBox().overlaps(box)) return false;
            }
        }
        Material before = block.getType();
        boolean free = before.isAir() || (block.isReplaceable() && before != Material.WATER
                && before != Material.LAVA && before != Material.FIRE && before != Material.SOUL_FIRE);
        if (!free) return false;
        tempBlocks.put(block, block.getBlockData());
        block.setType(type, false);
        ctx.schedule(() -> restoreTemp(block), Math.max(1, ticks), 0);
        return true;
    }

    private void restoreTemp(Block block) {
        BlockData before = tempBlocks.remove(block);
        if (before != null) block.setBlockData(before, false);
    }

    private void restoreTempBlocks() {
        for (Map.Entry<Block, BlockData> e : new ArrayList<>(tempBlocks.entrySet())) {
            e.getKey().setBlockData(e.getValue(), false);
        }
        tempBlocks.clear();
    }

    // ------------------------------------------------------------------ Temporäre Attribute

    /**
     * Fügt einem beliebigen Lebewesen einen Attribut-Modifikator hinzu, der nach {@code ticks}
     * (spätestens am Rundenende bzw. beim Entfernen der Mutation) wieder verschwindet.
     * {@code ticks <= 0} = bis Rundenende.
     */
    protected final void tempAttribute(LivingEntity entity, Attribute attribute, double amount,
                                       AttributeModifier.Operation op, long ticks) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) return;
        NamespacedKey key = new NamespacedKey(ctx.plugin(), ("mut_" + id() + "_" + (tempCounter++)).replace('-', '_'));
        inst.addModifier(new AttributeModifier(key, amount, op));
        TempMod mod = new TempMod(entity, attribute, key);
        tempMods.add(mod);
        if (ticks > 0) ctx.schedule(() -> removeMod(mod), ticks, 0);
    }

    /** Friert ein Ziel für {@code ticks} ein (keine Bewegung, kein Springen) mit Frost-Optik. */
    protected final void freeze(LivingEntity target, long ticks) {
        tempAttribute(target, Attribute.MOVEMENT_SPEED, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1, ticks);
        tempAttribute(target, Attribute.JUMP_STRENGTH, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1, ticks);
        target.setFreezeTicks(Math.max(target.getFreezeTicks(), (int) ticks + 140));
        target.setVelocity(target.getVelocity().setX(0).setZ(0));
    }

    private void removeMod(TempMod mod) {
        if (!tempMods.remove(mod)) return;
        AttributeInstance inst = mod.entity.getAttribute(mod.attribute);
        if (inst != null) inst.removeModifier(mod.key);
    }

    private void clearTempAttributes() {
        Iterator<TempMod> it = tempMods.iterator();
        while (it.hasNext()) {
            TempMod mod = it.next();
            AttributeInstance inst = mod.entity.getAttribute(mod.attribute);
            if (inst != null) inst.removeModifier(mod.key);
            it.remove();
        }
    }
}
