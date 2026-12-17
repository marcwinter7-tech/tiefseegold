package de.marc.arena.mutation.cards;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.StatType;
import de.marc.arena.mutation.core.ActiveMutation;
import de.marc.arena.mutation.core.ArenaMutation;
import de.marc.arena.mutation.core.Fx;
import de.marc.arena.mutation.core.Targeting;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.Deque;

import static de.marc.arena.api.Rarity.SECRET;

/**
 * Secret: extrem seltene Sonderziehung (höchstens eine pro Spieler und Match). Spielentscheidend –
 * stärker als jede mythische Karte, ohne echten Nachteil.
 */
public final class SecretCards {

    private SecretCards() {}

    static final int[] PRISM = {0xFF6BD5, 0xFFE14D, 0x4DFFF3, 0x8B7BFF, 0x7CFF8A};

    public static void register(MutationRegistry r) {
        r.register(Phoenixherz::new);
        r.register(Seelenschnitter::new);
        r.register(Weltenbrecher::new);
        r.register(Zeitumkehr::new);
    }

    /** Prisma-Funkeln (Regenbogen-Staub). */
    static void prism(Location at, int n, double spread) {
        for (int i = 0; i < n; i++) Fx.dust(at, Color.fromRGB(PRISM[i % PRISM.length]), 1.2f, 1, spread);
    }

    static final class Phoenixherz extends ArenaMutation {
        private boolean used;
        private long until;
        Phoenixherz() {
            super("phoenixherz", "Phönixherz", SECRET, Material.NETHER_STAR,
                    "<gray>Einmal pro Runde: Ein tödlicher Treffer lässt dich <aqua>in Flammen wiedergeboren</aqua> werden – <green>volle Heilung</green>, 3 s unverwundbar, und die Wiedergeburt schleudert alle Gegner in 6 Blöcken weg (6 Schaden). Dazu dauerhaft +6 Max. Leben.", "verteidigung", "secret");
        }
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, 6); refresh(); }
        @Override public void onRoundStart() { used = false; until = 0; }
        @Override public void onDamaged(DamageInfo info) { if (System.currentTimeMillis() < until) info.setCancelled(true); }
        @Override public boolean onLethalDamage(DamageInfo info) {
            if (used) return false;
            used = true;
            until = System.currentTimeMillis() + 3000;
            owner.setHealth(maxHealth());
            owner.setFireTicks(0);
            Location c = loc();
            Fx.sound(c, Sound.ITEM_TOTEM_USE, 1f, 0.8f);
            Fx.sound(c, Sound.ENTITY_BLAZE_SHOOT, 1f, 0.5f);
            Fx.particle(c.clone().add(0, 1, 0), Particle.FLAME, 120, 1.2, 0.15);
            Fx.particle(c.clone().add(0, 1, 0), Particle.TOTEM_OF_UNDYING, 80, 0.8, 0.6);
            for (LivingEntity e : Targeting.inRadius(enemies(), c, 6)) {
                hurt(e, 6);
                Vector v = e.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
                e.setVelocity(v.normalize().multiply(1.4).setY(0.7));
            }
            repeat(0, 3, 20, i -> Fx.helix(loc(), 0.8, 2.4, 14, 1.5, l -> Fx.particle(l, Particle.FLAME, 1, 0, 0)));
            bar("<gradient:#FFE14D:#FF6B3A><bold>PHÖNIXHERZ</bold></gradient> <gray>– du stehst wieder auf!");
            return true;
        }
    }

    static final class Seelenschnitter extends ArenaMutation {
        private int souls;
        Seelenschnitter() {
            super("seelenschnitter", "Seelenschnitter", SECRET, Material.ECHO_SHARD,
                    "<gray>Jeder Kill und jeder Assist erntet eine Seele: <green>dauerhaft +8 % Schaden, +2 Max. Leben</green> und <green>+3 % Tempo</green> – für den Rest des Matches, ohne Obergrenze. Beim Ernten heilst du 6 Leben.", "kampf", "secret");
        }
        private void reap(Player victim) {
            souls++;
            stat(StatType.DAMAGE, 0.08);
            stat(StatType.MAX_HEALTH, 2);
            stat(StatType.MOVE_SPEED, 0.03);
            refresh();
            heal(6);
            Location from = victim.getLocation().add(0, 1, 0);
            Fx.line(from, owner.getLocation().add(0, 1, 0), 0.4, l -> Fx.particle(l, Particle.SCULK_SOUL, 1, 0.05, 0));
            Fx.sound(loc(), Sound.PARTICLE_SOUL_ESCAPE, 1f, 1.4f);
            bar("<aqua><bold>Seelenschnitter</bold> <gray>– " + souls + " Seelen");
        }
        @Override public void onKill(Player victim) { reap(victim); }
        @Override public void onAssist(Player victim) { reap(victim); }
        @Override public void onTick(int tick) { if (souls > 0 && tick % 20 == 0 && fighting()) Fx.particle(loc().add(0, 2.2, 0), Particle.SCULK_SOUL, Math.min(4, 1 + souls / 3), 0.3, 0.01); }
    }

    static final class Weltenbrecher extends ActiveMutation {
        Weltenbrecher() {
            super("weltenbrecher", "Weltenbrecher", SECRET, Material.HEAVY_CORE,
                    "<gray>Du zerschmetterst die Arena: Nach 1 s Aufladen trifft eine Schockwelle <aqua>alle Gegner in 30 Blöcken</aqua> – sie verlieren <red>35 % ihres aktuellen Lebens</red> (mind. 4), werden hochgeschleudert und 3 s verlangsamt.", 55, "kampf", "kontrolle", "secret");
        }
        @Override protected boolean activate() {
            if (Targeting.inRadius(enemies(), loc(), 30).isEmpty()) return noTarget();
            Location c = loc();
            Fx.sound(c, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.2f, 0.8f);
            repeat(0, 2, 10, i -> Fx.ring(loc().add(0, 0.2, 0), 1 + i * 0.6, 24, l -> prism(l, 1, 0)));
            later(20, () -> {
                Location at = loc();
                Fx.sound(at, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.5f, 0.7f);
                Fx.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.5f);
                for (int r = 2; r <= 30; r += 2) {
                    final int rr = r;
                    later(r / 2, () -> Fx.ring(at.clone().add(0, 0.3, 0), rr, 20 + rr * 3, l -> prism(l, 1, 0.1)));
                }
                for (LivingEntity e : Targeting.inRadius(enemies(), at, 30)) {
                    hurt(e, Math.max(4, e.getHealth() * 0.35));
                    e.setVelocity(e.getVelocity().setY(1.1));
                    Fx.potion(e, PotionEffectType.SLOWNESS, 60, 2);
                }
            });
            return true;
        }
    }

    static final class Zeitumkehr extends ActiveMutation {
        private final Deque<Object[]> history = new ArrayDeque<>();
        Zeitumkehr() {
            super("zeitumkehr", "Zeitumkehr", SECRET, Material.CLOCK,
                    "<gray>Dreh die Zeit zurück: Du springst an deine <aqua>Position und dein Leben von vor 5 Sekunden</aqua> zurück (nur nach oben), alle Abklingzeiten deiner anderen Fähigkeiten laufen sofort ab und du erhältst 4 s Tempo II.", 40, "bewegung", "verteidigung", "secret");
        }
        @Override public void onRoundStart() { history.clear(); }
        @Override public void onTick(int tick) {
            if (!fighting()) return;
            if (tick % 5 == 0) {
                history.addLast(new Object[]{loc(), owner.getHealth()});
                while (history.size() > 21) history.removeFirst();
            }
        }
        @Override protected boolean activate() {
            if (history.isEmpty()) return fail("Noch keine Zeit vergangen!");
            Object[] past = history.peekFirst();
            Location from = loc();
            Location to = ((Location) past[0]).clone();
            to.setYaw(from.getYaw());
            to.setPitch(from.getPitch());
            double hp = (Double) past[1];
            Fx.line(from.clone().add(0, 1, 0), to.clone().add(0, 1, 0), 0.35, l -> prism(l, 1, 0.05));
            owner.teleport(to);
            if (hp > owner.getHealth()) owner.setHealth(Math.min(maxHealth(), hp));
            for (de.marc.arena.api.Mutation m : ctx.mutations(owner)) if (!m.id().equals(id())) ctx.resetCooldown(owner, m.id());
            Fx.potion(owner, PotionEffectType.SPEED, 80, 1);
            Fx.sound(to, Sound.BLOCK_BELL_RESONATE, 1f, 1.6f);
            Fx.sound(to, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.6f);
            prism(to.clone().add(0, 1, 0), 30, 0.6);
            history.clear();
            return true;
        }
    }
}
