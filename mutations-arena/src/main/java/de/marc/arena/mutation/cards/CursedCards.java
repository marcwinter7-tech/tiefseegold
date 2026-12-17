package de.marc.arena.mutation.cards;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.StatType;
import de.marc.arena.mutation.core.ActiveMutation;
import de.marc.arena.mutation.core.ArenaMutation;
import de.marc.arena.mutation.core.Fx;
import de.marc.arena.mutation.core.StatMutation;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import static de.marc.arena.api.Rarity.CURSED;

/**
 * Verflucht: sehr seltene Sonderziehung. Jede Karte ist auf ihre Art stärker als eine legendäre –
 * dafür mit einem schweren, spürbaren Fluch.
 */
public final class CursedCards {

    private CursedCards() {}

    public static void register(MutationRegistry r) {
        r.register(() -> new StatMutation("glaeserne-kanone", "Gläserne Kanone", CURSED, Material.GLASS,
                "<gray><green>+120 %</green> Schaden. <dark_green>Fluch:</dark_green> Du hast nur noch die <red>Hälfte</red> deines Max. Lebens (−10).", "kampf", "fluch")
                .with(StatType.DAMAGE, 1.2).with(StatType.MAX_HEALTH, -10));
        r.register(Blutpakt::new);
        r.register(Midasfluch::new);
        r.register(Besessenheit::new);
        r.register(Untot::new);
        r.register(Seelenhandel::new);
    }

    /** Wiederkehrendes Fluch-Partikel am Besitzer. */
    static void curseFx(Location at) {
        Fx.dust(at, Color.fromRGB(0x5BCF2A), 1.0f, 2, 0.35);
        Fx.dust(at, Color.fromRGB(0x1A0F22), 1.4f, 1, 0.35);
    }

    static final class Blutpakt extends ArenaMutation {
        Blutpakt() {
            super("blutpakt", "Blutpakt", CURSED, Material.WITHER_ROSE,
                    "<gray><green>+60 %</green> Schaden und <green>+25 %</green> Krit-Chance. <dark_green>Fluch:</dark_green> Du kannst dich <red>überhaupt nicht heilen</red> – keine Tränke, kein Lebensraub, keine Regeneration.", "kampf", "fluch");
        }
        @Override public void onAcquire() {
            stat(StatType.DAMAGE, 0.6);
            stat(StatType.CRIT_CHANCE, 0.25);
            stat(StatType.HEALING_POWER, -1.0);
            stat(StatType.LIFESTEAL, -1.0);
            refresh();
        }
        @Override public void onTick(int tick) { if (tick % 30 == 0 && fighting()) curseFx(loc().add(0, 1, 0)); }
    }

    static final class Midasfluch extends ArenaMutation {
        Midasfluch() {
            super("midasfluch", "Midasfluch", CURSED, Material.RAW_GOLD,
                    "<gray>Jeder Treffer bringt dir <gold>4 Gold</gold>, jeder Kill <gold>+150 Gold</gold>, dazu +50 % Goldbonus. <dark_green>Fluch:</dark_green> Dein Körper wird zu Gold – <red>+35 % erlittener Schaden</red> und −15 % Tempo.", "gold", "fluch");
        }
        @Override public void onAcquire() {
            stat(StatType.GOLD_BONUS, 0.5);
            stat(StatType.DAMAGE_REDUCTION, -0.35);
            stat(StatType.MOVE_SPEED, -0.15);
            refresh();
        }
        @Override public void onAttack(DamageInfo info) {
            if (!ctx.isEnemyTarget(owner, info.victim())) return;
            ctx.addGold(owner, 4, "Midasfluch", false);
            Fx.item(info.victim().getLocation().add(0, 1, 0), Material.GOLD_NUGGET, 3, 0.3, 0.1);
        }
        @Override public void onKill(Player victim) {
            ctx.addGold(owner, 150, "Midasfluch", false);
            Fx.sound(loc(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 0.6f);
        }
        @Override public void onTick(int tick) { if (tick % 20 == 0 && fighting()) Fx.dust(loc().add(0, 1, 0), Color.fromRGB(0xFFC83A), 1f, 2, 0.35); }
    }

    static final class Besessenheit extends ArenaMutation {
        private Location last;
        private int still;
        Besessenheit() {
            super("besessenheit", "Besessenheit", CURSED, Material.PHANTOM_MEMBRANE,
                    "<gray>Ein Dämon treibt dich an: <green>+45 %</green> Tempo, +30 % Sprungkraft, +20 % Schaden. <dark_green>Fluch:</dark_green> Stehst du länger als 1,5 s still, verlierst du <red>1 Leben pro Sekunde</red>.", "bewegung", "fluch");
        }
        @Override public void onAcquire() {
            stat(StatType.MOVE_SPEED, 0.45);
            stat(StatType.JUMP_STRENGTH, 0.30);
            stat(StatType.DAMAGE, 0.20);
            refresh();
        }
        @Override public void onRoundStart() { last = null; still = 0; }
        @Override public void onTick(int tick) {
            if (!fighting() || tick % 10 != 0) return;
            Location now = loc();
            if (last != null && last.getWorld() == now.getWorld() && last.distanceSquared(now) < 0.04) still += 10; else still = 0;
            last = now;
            if (still >= 30 && still % 20 == 10) {
                if (owner.getHealth() > 1.5) owner.setHealth(Math.max(1, owner.getHealth() - 1.0));
                Fx.sound(now, Sound.ENTITY_VEX_HURT, 0.6f, 0.6f);
                curseFx(now.clone().add(0, 1, 0));
                bar("<dark_green>Der Dämon wird ungeduldig – <red>beweg dich!</red>");
            }
        }
    }

    static final class Untot extends ArenaMutation {
        private boolean used;
        Untot() {
            super("untot", "Untot", CURSED, Material.ZOMBIE_HEAD,
                    "<gray>Einmal pro Runde stehst du nach einem tödlichen Treffer <green>mit 40 % Leben wieder auf</green> und bist 2 s unverwundbar. <dark_green>Fluch:</dark_green> −6 Max. Leben und <red>keine natürliche Regeneration</red>.", "verteidigung", "fluch");
        }
        private long until;
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, -6); stat(StatType.REGENERATION, -1.0); refresh(); }
        @Override public void onRoundStart() { used = false; until = 0; }
        @Override public void onDamaged(DamageInfo info) { if (System.currentTimeMillis() < until) info.setCancelled(true); }
        @Override public boolean onLethalDamage(DamageInfo info) {
            if (used) return false;
            used = true;
            until = System.currentTimeMillis() + 2000;
            owner.setHealth(Math.max(1, maxHealth() * 0.4));
            Fx.sound(loc(), Sound.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 1f, 0.6f);
            Fx.particle(loc().add(0, 1, 0), Particle.SOUL, 30, 0.5, 0.05);
            repeat(0, 4, 10, i -> curseFx(loc().add(0, 0.2 + i * 0.2, 0)));
            bar("<dark_green><bold>UNTOT</bold> <gray>– du erhebst dich wieder!");
            return true;
        }
    }

    static final class Seelenhandel extends ActiveMutation {
        Seelenhandel() {
            super("seelenhandel", "Seelenhandel", CURSED, Material.SOUL_LANTERN,
                    "<gray>Opfere <red>die Hälfte</red> deines aktuellen Lebens: 6 s lang <green>doppelter Schaden</green> und +30 % Tempo. <dark_green>Fluch:</dark_green> Das Opfer ist echt – es kann dich nicht töten, aber auf 1 Leben bringen.", 22, "kampf", "fluch");
        }
        @Override protected boolean activate() {
            double cost = owner.getHealth() / 2;
            owner.setHealth(Math.max(1, owner.getHealth() - cost));
            buff(StatType.DAMAGE, 1.0, 120);
            buff(StatType.MOVE_SPEED, 0.30, 120);
            Fx.sound(loc(), Sound.PARTICLE_SOUL_ESCAPE, 1f, 0.6f);
            Fx.sound(loc(), Sound.ENTITY_WITHER_AMBIENT, 0.5f, 1.4f);
            repeat(0, 3, 40, i -> Fx.helix(loc(), 0.6, 2.0, 10, 1.2, l -> curseFx(l)));
            return true;
        }
    }
}
