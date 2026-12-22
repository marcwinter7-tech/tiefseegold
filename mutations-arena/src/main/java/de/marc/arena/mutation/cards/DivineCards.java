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

import static de.marc.arena.api.Rarity.DIVINE;

/** Göttlich (4 Karten): jede gibt es nur einmal pro Match. */
public final class DivineCards {

    private DivineCards() {}

    static final Color GOLD = Color.fromRGB(0xFFD76A);

    public static void register(MutationRegistry r) {
        r.register(ZornDesHimmels::new);
        r.register(Aegis::new);
        r.register(WaageDerGoetter::new);
        r.register(JuengsterTag::new);
    }

    static final class ZornDesHimmels extends ArenaMutation {
        private int hits;
        ZornDesHimmels() {
            super("zorn-des-himmels", "Zorn des Himmels", DIVINE, Material.TRIDENT,
                    "<gray>Jeder <yellow>5.</yellow> volle Treffer ruft einen Blitz: <red>4</red> wahrer Schaden an allen Gegnern im Umkreis von 3 Blöcken.", "kampf");
        }
        @Override public void onAttack(DamageInfo i) {
            if (i.isAbility() || i.isSummon()) return;
            if (++hits % 5 != 0) { if (hits % 5 == 4) bar("<gradient:#FFFFFF:#FFD76A><bold>Der nächste Treffer ruft den Himmel!"); return; }
            LivingEntity v = i.victim();
            Location at = v.getLocation();
            later(2, () -> {
                at.getWorld().strikeLightningEffect(at);
                Fx.ring(at.clone().add(0, 0.2, 0), 3, 36, l -> Fx.dust(l, GOLD, 1.6f, 1, 0));
                Fx.particle(at.clone().add(0, 1, 0), Particle.END_ROD, 40, 0.5, 0.2);
                for (LivingEntity e : Targeting.inRadius(enemies(), at, 3)) hurtTrue(e, 4);
            });
        }
    }

    static final class Aegis extends ArenaMutation {
        private int now, next;
        Aegis() {
            super("aegis", "Aegis", DIVINE, Material.SHIELD,
                    "<gray>Alle <yellow>8 s</yellow> fängt ein goldener Schild den nächsten Treffer komplett ab und wirft ihn auf den Angreifer zurück.", "verteidigung");
        }
        @Override public void onRoundStart() { now = 0; next = 0; }
        @Override public void onTick(int tick) {
            now = tick;
            if (tick < next) return;
            if (tick == next || tick - next < 5 && tick > 0) Fx.sound(loc(), Sound.BLOCK_BEACON_POWER_SELECT, 0.4f, 1.8f);
            // Schild kreist sichtbar um den Träger, damit Gegner ihn einplanen können
            double a = tick * 0.12;
            for (int k = 0; k < 3; k++) {
                double b = a + k * Math.PI * 2 / 3;
                Fx.dust(loc().add(Math.cos(b) * 0.9, 1, Math.sin(b) * 0.9), GOLD, 1.3f, 2, 0.05);
            }
        }
        @Override public void onDamaged(DamageInfo i) {
            Player a = i.attacker();
            if (a == null || now < next || i.damage() <= 0) return;
            next = now + 160;
            double back = Math.min(10, i.damage());
            i.setCancelled(true);
            Fx.sphere(Fx.center(owner), 1.3, 60, l -> Fx.dust(l, GOLD, 1.2f, 1, 0));
            Fx.sound(loc(), Sound.ITEM_SHIELD_BLOCK, 1.2f, 0.7f);
            Fx.sound(loc(), Sound.BLOCK_BELL_RESONATE, 0.6f, 1.6f);
            later(1, () -> { if (inFight(a)) { hurt(a, back); Fx.line(Fx.center(owner), Fx.center(a), 0.4, l -> Fx.dust(l, GOLD, 1.1f, 1, 0)); } });
        }
    }

    static final class WaageDerGoetter extends ArenaMutation {
        WaageDerGoetter() {
            super("waage-der-goetter", "Waage der Götter", DIVINE, Material.LIGHT_WEIGHTED_PRESSURE_PLATE,
                    "<gray>Hast du weniger Leben als dein Gegner, machst du <red>25 %</red> mehr Schaden. Hast du mehr, nimmst du <green>25 %</green> weniger.", "kampf", "verteidigung");
        }
        @Override public void onAttack(DamageInfo i) {
            if (owner.getHealth() >= i.victim().getHealth()) return;
            i.multiplyDamage(1.25);
            Fx.dust(Fx.center(i.victim()), Color.fromRGB(0xFFB93B), 1.3f, 8, 0.3);
        }
        @Override public void onDamaged(DamageInfo i) {
            if (i.attacker() == null || owner.getHealth() <= i.attacker().getHealth()) return;
            i.multiplyDamage(0.75);
            Fx.dust(Fx.center(owner), Color.fromRGB(0x8FC8FF), 1.3f, 8, 0.3);
        }
    }

    static final class JuengsterTag extends ActiveMutation {
        private boolean used;
        private final java.util.Map<Player, long[]> times = new java.util.HashMap<>();
        JuengsterTag() {
            super("juengster-tag", "Jüngster Tag", DIVINE, Material.BEACON,
                    "<gray>Einmal pro Runde: <yellow>6 s</yellow> lang wird es taghell. Alle Gegner leuchten durch Wände und können sich nicht heilen, du bist <aqua>20 %</aqua> schneller.", 30, "kampf");
        }
        @Override public void onRoundStart() { used = false; }
        @Override protected boolean activate() {
            if (used) return fail("Erst nächste Runde wieder!");
            used = true;
            java.util.List<Player> all = new java.util.ArrayList<>(enemyPlayers());
            all.addAll(allies());
            all.add(owner);
            for (Player p : all) {
                times.put(p, new long[]{p.getPlayerTimeOffset(), p.isPlayerTimeRelative() ? 1 : 0});
                p.setPlayerTime(6000, false);
                p.playSound(p.getLocation(), Sound.BLOCK_BELL_RESONATE, 1f, 0.6f);
                p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f, 1.4f);
            }
            for (LivingEntity e : enemies()) Fx.potion(e, PotionEffectType.GLOWING, 120, 0);
            for (Player p : enemyPlayers()) { ctx.blockHealing(p, 120); tell(p, "<gradient:#FFFFFF:#FFD76A><bold>Der Jüngste Tag! Keine Heilung."); }
            buff(StatType.MOVE_SPEED, 0.20, 120);
            repeat(1, 5, 24, true, i -> Fx.particle(loc().add(0, 2.4, 0), Particle.END_ROD, 4, 0.5, 0.05));
            later(120, this::restore);
            return true;
        }
        private void restore() {
            for (var e : times.entrySet()) {
                Player p = e.getKey();
                if (!p.isOnline()) continue;
                if (e.getValue()[0] == 0 && e.getValue()[1] == 1) p.resetPlayerTime();
                else p.setPlayerTime(e.getValue()[0], e.getValue()[1] == 1);
            }
            times.clear();
        }
        @Override protected void roundEnd(boolean won) { restore(); }
        @Override public void onRemove() { restore(); super.onRemove(); }
    }
}
