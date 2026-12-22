package de.marc.arena.mutation.cards;

import de.marc.arena.api.*;
import de.marc.arena.mutation.core.*;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static de.marc.arena.api.Rarity.GLITCH;

/** Glitch (4 Karten): wirken jede Runde anders. */
public final class GlitchCards {

    private GlitchCards() {}

    static MutationRegistry registry;

    public static void register(MutationRegistry r) {
        registry = r;
        r.register(Fehler404::new);
        r.register(Lag::new);
        r.register(CopyPaste::new);
        r.register(Bluescreen::new);
    }

    static void pixels(Location at, int n) {
        Fx.dust(at, Color.fromRGB(0x35F2FF), 1.4f, n, 0.5);
        Fx.dust(at, Color.fromRGB(0xFF3EC8), 1.4f, n, 0.5);
    }

    /** Steckt für eine Runde eine andere, passive Mutation in sich und reicht alle Ereignisse an sie weiter. */
    abstract static class Borrowed extends ArenaMutation {
        private Mutation inner;

        Borrowed(String id, String name, Material icon, String text, String... tags) { super(id, name, GLITCH, icon, text, tags); }

        /** Auswahl der Karte für diese Runde oder null. */
        abstract String choose();
        abstract String label(String name);

        final boolean usable(Mutation m) {
            return m.kind() == MutationKind.PASSIVE && m.rarity() != Rarity.GLITCH && m.rarity() != Rarity.EVOLUTION
                    && !m.tags().contains("gold") && m.availableIn(ctx.mode()) && !ctx.hasMutation(owner, m.id());
        }

        @Override public void onRoundStart() {
            detach();
            whenCombat(() -> {
                String id = choose();
                if (id == null) return;
                boolean full = healthPct() > 0.99;
                Mutation m = registry.create(id);
                m.bind(ctx, owner);
                inner = m;
                m.onAcquire();
                m.onRoundStart();
                refresh();
                if (full) owner.setHealth(maxHealth());
                pixels(Fx.center(owner), 20);
                Fx.sound(loc(), Sound.BLOCK_VAULT_ACTIVATE, 0.8f, 1.6f);
                for (int k = 0; k < 4; k++) later(1 + k * 20, () -> { if (inner == m) bar(label(m.name())); });
            });
        }

        private void detach() {
            if (inner == null) return;
            Mutation m = inner;
            inner = null;
            m.onRemove();
            ctx.stats(owner).removeSource("mut:" + m.id());
            refresh();
        }

        private Mutation in() { if (inner != null && inner.owner() != owner) inner.bind(ctx, owner); return inner; }

        @Override protected void roundEnd(boolean won) { if (in() != null) { inner.onRoundEnd(won); detach(); } }
        @Override public void onRemove() { detach(); super.onRemove(); }
        @Override public void onTick(int t) { if (in() != null) inner.onTick(t); }
        @Override public void onAttack(DamageInfo i) { if (in() != null) inner.onAttack(i); }
        @Override public void onDamaged(DamageInfo i) { if (in() != null) inner.onDamaged(i); }
        @Override public boolean onLethalDamage(DamageInfo i) { return in() != null && inner.onLethalDamage(i); }
        @Override public void onKill(Player v) { if (in() != null) inner.onKill(v); }
        @Override public void onAssist(Player v) { if (in() != null) inner.onAssist(v); }
        @Override public void onDeath(Player k) { if (in() != null) inner.onDeath(k); }
        @Override public void onAllyDeath(Player a) { if (in() != null) inner.onAllyDeath(a); }
        @Override public void onShoot(Projectile p) { if (in() != null) inner.onShoot(p); }
        @Override public void onProjectileHit(Projectile p, Entity hit) { if (in() != null) inner.onProjectileHit(p, hit); }
        @Override public void onJump() { if (in() != null) inner.onJump(); }
        @Override public void onSneak(boolean s) { if (in() != null) inner.onSneak(s); }
    }

    static final class Fehler404 extends Borrowed {
        private String last = "";
        Fehler404() {
            super("fehler-404", "Fehler 404", Material.BARRIER,
                    "<gray>Du bekommst jede Runde eine andere zufällige <dark_purple>epische</dark_purple> Mutation. Welche, steht erst beim Rundenstart da.", "chaos");
        }
        @Override String choose() {
            List<Mutation> pool = new ArrayList<>();
            for (Mutation m : registry.byRarity(Rarity.EPIC)) if (usable(m) && !m.id().equals(last)) pool.add(m);
            if (pool.isEmpty()) return null;
            return last = pool.get(ctx.random().nextInt(pool.size())).id();
        }
        @Override String label(String name) { return "<#FF3EC8><bold>Fehler 404:</bold> <white>" + name + " <gray>gefunden"; }
    }

    static final class CopyPaste extends Borrowed {
        CopyPaste() {
            super("copy-paste", "Copy & Paste", Material.PAPER,
                    "<gray>Zu jedem Rundenstart kopierst du eine zufällige passive Mutation deines Gegners, nur für diese Runde.", "chaos");
        }
        @Override String choose() {
            List<String> pool = new ArrayList<>();
            for (Player p : enemyPlayers()) for (Mutation m : ctx.mutations(p)) if (usable(m)) pool.add(m.id());
            // Gegner hat nichts Kopierbares: irgendeine seltene Karte
            if (pool.isEmpty()) for (Mutation m : registry.byRarity(Rarity.RARE)) if (usable(m)) pool.add(m.id());
            return pool.isEmpty() ? null : pool.get(ctx.random().nextInt(pool.size()));
        }
        @Override String label(String name) { return "<#35F2FF><bold>Kopiert:</bold> <white>" + name; }
    }

    static final class Lag extends ArenaMutation {
        private static final class Late { Player from; double amount; int in; }
        private final List<Late> queue = new ArrayList<>();
        private boolean paying;
        Lag() {
            super("lag", "Lag", GLITCH, Material.COMPARATOR,
                    "<gray><yellow>30 %</yellow> des Schadens gegen dich kommen erst 3 s später an. Besiegst du vorher jemanden, wird dieser Schaden gelöscht.", "verteidigung");
        }
        @Override public void onRoundStart() { queue.clear(); }
        @Override public void onDamaged(DamageInfo i) {
            if (paying || i.attacker() == null || i.damage() <= 0) return;
            Late l = new Late();
            l.from = i.attacker();
            l.amount = i.damage() * 0.3;
            l.in = 12;
            queue.add(l);
            i.multiplyDamage(0.7);
        }
        @Override public void onTick(int tick) {
            if (queue.isEmpty()) return;
            double due = 0, open = 0;
            Player from = null;
            for (var it = queue.iterator(); it.hasNext(); ) {
                Late l = it.next();
                if (--l.in <= 0) { due += l.amount; from = l.from; it.remove(); } else open += l.amount;
            }
            if (tick % 10 == 0 && open > 0) pixels(loc().add(0, 2.2, 0), 2);
            if (due <= 0 || from == null || !from.isOnline()) return;
            paying = true;
            try { deal(ctx, from, owner, due, false, name()); } finally { paying = false; }
            pixels(Fx.center(owner), 8);
        }
        @Override public void onKill(Player victim) {
            if (queue.isEmpty()) return;
            queue.clear();
            bar("<#35F2FF><bold>Verbindung wiederhergestellt!</bold> <gray>Schaden gelöscht");
            Fx.sound(loc(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 2f);
            pixels(Fx.center(owner), 25);
        }
        @Override protected void roundEnd(boolean won) { queue.clear(); }
    }

    static final class Bluescreen extends ActiveMutation {
        private Player victim;
        private int[] order;
        Bluescreen() {
            super("bluescreen", "Bluescreen", GLITCH, Material.ENDER_EYE,
                    "<gray>Der anvisierte Gegner sieht <yellow>2 s</yellow> lang nur Bildfehler, und seine Hotbar wird 6 s durcheinandergewürfelt.", 35, "kontrolle");
        }
        @Override protected boolean activate() {
            LivingEntity t = Targeting.looked(owner, enemies(), 30, 25);
            if (t == null) return noTarget();
            Fx.line(eye(), Fx.center(t), 0.6, l -> pixels(l, 1));
            pixels(Fx.center(t), 30);
            Fx.sound(loc(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1f, 1.8f);
            Fx.potion(t, PotionEffectType.SLOWNESS, 40, 1);
            hurt(t, 2);
            if (!(t instanceof Player p)) return true;
            restore();
            Showpiece.playBluescreen(p, 40);
            List<Integer> slots = new ArrayList<>();
            for (int s = 0; s < 9; s++) slots.add(s);
            Collections.shuffle(slots, ctx.random());
            order = new int[9];
            for (int s = 0; s < 9; s++) order[s] = slots.get(s);
            victim = p;
            PlayerInventory inv = p.getInventory();
            ItemStack[] old = new ItemStack[9];
            for (int s = 0; s < 9; s++) old[s] = inv.getItem(s);
            for (int s = 0; s < 9; s++) inv.setItem(order[s], old[s]);
            int[] mine = order;
            later(120, () -> { if (order == mine) restore(); });
            return true;
        }
        /** Hotbar zurücksortieren; verschiebt nur Stapel, es geht nie etwas verloren. */
        private void restore() {
            if (victim == null) return;
            Player p = victim;
            int[] o = order;
            victim = null;
            order = null;
            if (!p.isOnline()) return;
            PlayerInventory inv = p.getInventory();
            ItemStack[] now = new ItemStack[9];
            for (int s = 0; s < 9; s++) now[s] = inv.getItem(s);
            for (int s = 0; s < 9; s++) inv.setItem(s, now[o[s]]);
        }
        @Override protected void roundEnd(boolean won) { restore(); }
        @Override public void onRemove() { restore(); super.onRemove(); }
    }
}
