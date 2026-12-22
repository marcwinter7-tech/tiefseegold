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

import static de.marc.arena.api.Rarity.COMMON;

/** Gewöhnlich, zweiter Satz (40 Karten): kleine Werte und einfache Bedingungen. */
public final class CommonCards2 {

    private CommonCards2() {}

    public static void register(MutationRegistry r) {
        r.register(() -> new StatMutation("kraftpaket", "Kraftpaket", COMMON, Material.COOKED_BEEF,
                "<gray>+5 % Schaden und +1 Max. Leben.", "kampf").with(StatType.DAMAGE, 0.05).with(StatType.MAX_HEALTH, 1));
        r.register(() -> new StatMutation("leichtfuss", "Leichtfuß", COMMON, Material.LEATHER_BOOTS,
                "<gray>+5 % Tempo und etwas höhere Sprünge.", "bewegung").with(StatType.MOVE_SPEED, 0.05).with(StatType.JUMP_STRENGTH, 0.10));
        r.register(() -> new StatMutation("standfest", "Standfest", COMMON, Material.ANVIL,
                "<gray>40 % weniger Rückstoß und +1 Max. Leben.", "verteidigung").with(StatType.KNOCKBACK_RESIST, 0.4).with(StatType.MAX_HEALTH, 1));
        r.register(() -> new StatMutation("zwergenwuchs", "Zwergenwuchs", COMMON, Material.BROWN_MUSHROOM,
                "<gray>Du bist 12 % kleiner und weichst 4 % der Treffer aus.", "verteidigung").with(StatType.SIZE, -0.12).with(StatType.DODGE_CHANCE, 0.04));
        r.register(() -> new StatMutation("breitschultrig", "Breitschultrig", COMMON, Material.IRON_LEGGINGS,
                "<gray>+4 Max. Leben, aber du bist 10 % größer.", "verteidigung").with(StatType.SIZE, 0.10).with(StatType.MAX_HEALTH, 4));
        r.register(() -> new StatMutation("krallen", "Krallen", COMMON, Material.PRISMARINE,
                "<gray>Jeder volle Treffer macht 0,6 Schaden mehr.", "kampf").with(StatType.FLAT_DAMAGE, 0.6));
        r.register(() -> new StatMutation("zielwasser", "Zielwasser", COMMON, Material.GLASS_BOTTLE,
                "<gray>+7 % Fernkampfschaden und +3 % Krit-Chance.", "fernkampf").with(StatType.PROJECTILE_DAMAGE, 0.07).with(StatType.CRIT_CHANCE, 0.03));
        r.register(() -> new StatMutation("vorschlaghammer", "Vorschlaghammer", COMMON, Material.STONE_PICKAXE,
                "<gray>+3 % Schaden und deutlich mehr Rückstoß.", "kampf").with(StatType.DAMAGE, 0.03).with(StatType.ATTACK_KNOCKBACK, 0.4));
        r.register(() -> new StatMutation("sprungfeder", "Sprungfeder", COMMON, Material.RABBIT_STEW,
                "<gray>Du springst 20 % höher und nimmst 10 % weniger Rückstoß.", "bewegung").with(StatType.JUMP_STRENGTH, 0.20).with(StatType.KNOCKBACK_RESIST, 0.10));
        r.register(() -> new StatMutation("schnelle-finger", "Schnelle Finger", COMMON, Material.LEVER,
                "<gray>Deine Fähigkeiten laden 8 % schneller.", "kampf").with(StatType.COOLDOWN_REDUCTION, 0.08));
        r.register(Fruehaufsteher::new);
        r.register(Spaetzuender::new);
        r.register(Einzelgaenger::new);
        r.register(Fruehstueck::new);
        r.register(Apfelkern::new);
        r.register(Stolperdraht::new);
        r.register(Rueckendeckung::new);
        r.register(Frontalangriff::new);
        r.register(Hoehenluft::new);
        r.register(Underdog::new);
        r.register(Uebermut::new);
        r.register(Anlauf::new);
        r.register(Ducker::new);
        r.register(Pfeilpanzer::new);
        r.register(Klingenpanzer::new);
        r.register(Zauberhaut::new);
        r.register(DoppelterBoden::new);
        r.register(Eisspitze::new);
        r.register(Leuchtspur::new);
        r.register(Kurzstrecke::new);
        r.register(Fernsicht::new);
        r.register(Kettenhund::new);
        r.register(Taschengeld::new);
        r.register(Trostpreis::new);
        r.register(Trophaeenjaeger::new);
        r.register(Dreiklang::new);
        r.register(Siegeslaune::new);
        r.register(Assistent::new);
        r.register(Abroller::new);
        r.register(LetzteReserve::new);
    }

    static final class Fruehaufsteher extends ArenaMutation {
        Fruehaufsteher() { super("fruehaufsteher", "Frühaufsteher", COMMON, Material.BELL, "<gray>In den ersten <yellow>12 s</yellow> jeder Runde bist du 18 % schneller.", "bewegung"); }
        @Override public void onRoundStart() { whenCombat(() -> buff(StatType.MOVE_SPEED, 0.18, 240)); }
    }

    static final class Spaetzuender extends ArenaMutation {
        Spaetzuender() { super("spaetzuender", "Spätzünder", COMMON, Material.CANDLE, "<gray>Ab <yellow>35 s</yellow> Kampfdauer verursachst du 12 % mehr Schaden.", "kampf"); }
        @Override public void onTick(int tick) { if (toggle("spaet", tick >= 700, StatType.DAMAGE, 0.12)) bar("<gold>Spätzünder gezündet!"); }
    }

    static final class Einzelgaenger extends ArenaMutation {
        Einzelgaenger() { super("einzelgaenger", "Einzelgänger", COMMON, Material.DEAD_BUSH, "<gray>Ohne Verbündeten in 10 Blöcken: +5 % Schaden und 4 % weniger Schaden an dir.", "kampf"); }
        @Override public void onTick(int tick) {
            if (tick % 10 == 0) toggle("allein", Targeting.inRadius(allies(), loc(), 10).isEmpty(), StatType.DAMAGE, 0.05, StatType.DAMAGE_REDUCTION, 0.04);
        }
    }

    static final class Fruehstueck extends ArenaMutation {
        Fruehstueck() { super("fruehstueck", "Frühstück", COMMON, Material.BREAD, "<gray>Du startest jede Runde mit <yellow>2 goldenen Herzen</yellow> (30 s).", "verteidigung"); }
        @Override public void onRoundStart() { whenCombat(() -> Fx.potion(owner, PotionEffectType.ABSORPTION, 600, 0)); }
    }

    static final class Apfelkern extends ArenaMutation {
        Apfelkern() { super("apfelkern", "Apfelkern", COMMON, Material.APPLE, "<gray>Alle <yellow>15 s</yellow> heilst du <green>2</green> Leben.", "heilung"); }
        @Override public void onTick(int tick) { if (tick > 0 && tick % 300 == 0) { heal(2); Fx.particle(Fx.center(owner), Particle.HEART, 3, 0.4, 0); } }
    }

    static final class Stolperdraht extends ArenaMutation {
        Stolperdraht() { super("stolperdraht", "Stolperdraht", COMMON, Material.REDSTONE_TORCH, "<gray>Wer dich von <yellow>hinten</yellow> schlägt, wird 1,5 s verlangsamt.", "verteidigung", "kontrolle"); }
        @Override public void onDamaged(DamageInfo i) {
            if (i.isMelee() && i.attacker() != null && Targeting.isBehind(i.attacker(), owner)) Fx.potion(i.attacker(), PotionEffectType.SLOWNESS, 30, 1);
        }
    }

    static final class Rueckendeckung extends ArenaMutation {
        Rueckendeckung() { super("rueckendeckung", "Rückendeckung", COMMON, Material.ELYTRA, "<gray>Treffer von hinten machen 25 % weniger Schaden.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) { if (i.attacker() != null && Targeting.isBehind(i.attacker(), owner)) i.multiplyDamage(0.75); }
    }

    static final class Frontalangriff extends ArenaMutation {
        Frontalangriff() { super("frontalangriff", "Frontalangriff", COMMON, Material.GOAT_HORN, "<gray>Schaut dich dein Gegner an, machst du im Nahkampf 7 % mehr Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.isMelee() && Targeting.isInFront(owner, i.victim())) i.multiplyDamage(1.07); }
    }

    static final class Hoehenluft extends ArenaMutation {
        Hoehenluft() { super("hoehenluft", "Höhenluft", COMMON, Material.LADDER, "<gray>Stehst du mindestens 1 Block höher als dein Ziel: <red>+12 %</red> Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (loc().getY() - i.victim().getLocation().getY() >= 0.9) i.multiplyDamage(1.12); }
    }

    static final class Underdog extends ArenaMutation {
        Underdog() { super("underdog", "Underdog", COMMON, Material.WOLF_ARMOR, "<gray>Hat dein Gegner mehr Leben als du: <red>+8 %</red> Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.victim().getHealth() > owner.getHealth()) i.multiplyDamage(1.08); }
    }

    static final class Uebermut extends ArenaMutation {
        Uebermut() { super("uebermut", "Übermut", COMMON, Material.FIREWORK_ROCKET, "<gray>Über 85 % Leben machst du <red>12 %</red> mehr Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (healthPct() > 0.85) i.multiplyDamage(1.12); }
    }

    static final class Anlauf extends ArenaMutation {
        Anlauf() { super("anlauf", "Anlauf", COMMON, Material.GOLDEN_BOOTS, "<gray>Schläge aus dem Sprint machen 8 % mehr Schaden.", "kampf", "bewegung"); }
        @Override public void onAttack(DamageInfo i) { if (i.isMelee() && owner.isSprinting()) i.multiplyDamage(1.08); }
    }

    static final class Ducker extends ArenaMutation {
        Ducker() { super("ducker", "Ducker", COMMON, Material.SCAFFOLDING, "<gray>Beim Schleichen nimmst du 14 % weniger Schaden.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) { if (owner.isSneaking()) i.multiplyDamage(0.86); }
    }

    static final class Pfeilpanzer extends ArenaMutation {
        Pfeilpanzer() { super("pfeilpanzer", "Pfeilpanzer", COMMON, Material.CHAINMAIL_CHESTPLATE, "<gray>Projektile machen 15 % weniger Schaden an dir.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) { if (i.isProjectile()) i.multiplyDamage(0.85); }
    }

    static final class Klingenpanzer extends ArenaMutation {
        Klingenpanzer() { super("klingenpanzer", "Klingenpanzer", COMMON, Material.IRON_HELMET, "<gray>Nahkampftreffer machen 7 % weniger Schaden an dir.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) { if (i.isMelee() && i.attacker() != null) i.multiplyDamage(0.93); }
    }

    static final class Zauberhaut extends ArenaMutation {
        Zauberhaut() { super("zauberhaut", "Zauberhaut", COMMON, Material.LAPIS_BLOCK, "<gray>Fähigkeiten machen 16 % weniger Schaden an dir.", "verteidigung"); }
        @Override public void onDamaged(DamageInfo i) { if (i.isAbility() && !i.isTrueDamage()) i.multiplyDamage(0.84); }
    }

    static final class DoppelterBoden extends ArenaMutation {
        private boolean used;
        DoppelterBoden() { super("doppelter-boden", "Doppelter Boden", COMMON, Material.BARREL, "<gray>Der erste Treffer gegen dich in jeder Runde macht nur halben Schaden.", "verteidigung"); }
        @Override public void onRoundStart() { used = false; }
        @Override public void onDamaged(DamageInfo i) {
            if (used || i.attacker() == null) return;
            used = true;
            i.multiplyDamage(0.5);
            Fx.sound(loc(), Sound.ITEM_SHIELD_BLOCK, 0.8f, 1.2f);
        }
    }

    static final class Eisspitze extends ArenaMutation {
        Eisspitze() { super("eisspitze", "Eisspitze", COMMON, Material.TIPPED_ARROW, "<gray>Deine Projektile verlangsamen das Ziel 1 s.", "fernkampf", "kontrolle"); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile()) Fx.potion(i.victim(), PotionEffectType.SLOWNESS, 20, 0); }
    }

    static final class Leuchtspur extends ArenaMutation {
        Leuchtspur() { super("leuchtspur", "Leuchtspur", COMMON, Material.TORCH, "<gray>Projektiltreffer lassen das Ziel 5 s leuchten. +4 % Fernkampfschaden.", "fernkampf"); }
        @Override public void onAcquire() { stat(StatType.PROJECTILE_DAMAGE, 0.04); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile()) Fx.potion(i.victim(), PotionEffectType.GLOWING, 100, 0); }
    }

    static final class Kurzstrecke extends ArenaMutation {
        Kurzstrecke() { super("kurzstrecke", "Kurzstrecke", COMMON, Material.DISPENSER, "<gray>Projektile machen auf unter 8 Blöcken 14 % mehr Schaden.", "fernkampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile() && i.victim().getLocation().distance(loc()) < 8) i.multiplyDamage(1.14); }
    }

    static final class Fernsicht extends ArenaMutation {
        Fernsicht() { super("fernsicht", "Fernsicht", COMMON, Material.ENDER_EYE, "<gray>Projektile machen ab 16 Blöcken 16 % mehr Schaden.", "fernkampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.isProjectile() && i.victim().getLocation().distance(loc()) >= 16) i.multiplyDamage(1.16); }
    }

    static final class Kettenhund extends ArenaMutation {
        Kettenhund() { super("kettenhund", "Kettenhund", COMMON, Material.IRON_BARS, "<gray>Gegen verlangsamte Gegner: <red>+10 %</red> Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) { if (i.victim().hasPotionEffect(PotionEffectType.SLOWNESS)) i.multiplyDamage(1.10); }
    }

    static final class Taschengeld extends ArenaMutation {
        Taschengeld() { super("taschengeld", "Taschengeld", COMMON, Material.EMERALD, "<gray>Nach jeder Runde bekommst du <gold>30 Gold</gold>.", "gold"); }
        @Override protected void roundEnd(boolean won) { ctx.addGold(owner, 30, name(), false); }
    }

    static final class Trostpreis extends ArenaMutation {
        Trostpreis() { super("trostpreis", "Trostpreis", COMMON, Material.CAKE, "<gray>Verlierst du eine Runde, bekommst du <gold>65 Gold</gold>.", "gold"); }
        @Override protected void roundEnd(boolean won) { if (!won) ctx.addGold(owner, 65, name(), false); }
    }

    static final class Trophaeenjaeger extends ArenaMutation {
        Trophaeenjaeger() { super("trophaeenjaeger", "Trophäenjäger", COMMON, Material.SKELETON_SKULL, "<gray>Jeder Kill bringt <gold>25 Gold</gold> und heilt 2 Leben.", "gold", "heilung"); }
        @Override public void onKill(Player victim) { ctx.addGold(owner, 25, name(), false); heal(2); }
    }

    static final class Dreiklang extends ArenaMutation {
        private java.util.UUID last;
        private int row;
        Dreiklang() { super("dreiklang", "Dreiklang", COMMON, Material.NOTE_BLOCK, "<gray>Jeder 3. Nahkampftreffer in Folge auf denselben Gegner macht <red>+1,5</red> Schaden.", "kampf"); }
        @Override public void onAttack(DamageInfo i) {
            if (!i.isMelee()) return;
            java.util.UUID id = i.victim().getUniqueId();
            row = id.equals(last) ? row + 1 : 1;
            last = id;
            if (row % 3 == 0) i.addDamage(1.5);
            Fx.sound(loc(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.4f, row % 3 == 0 ? 1.5f : row % 3 == 1 ? 1f : 1.26f);
        }
    }

    static final class Siegeslaune extends ArenaMutation {
        Siegeslaune() { super("siegeslaune", "Siegeslaune", COMMON, Material.HONEY_BOTTLE, "<gray>Nach einem Kill: 6 s lang 20 % schneller und 2 Leben zurück.", "bewegung"); }
        @Override public void onKill(Player victim) { buff(StatType.MOVE_SPEED, 0.20, 120); heal(2); }
    }

    static final class Assistent extends ArenaMutation {
        Assistent() { super("assistent", "Assistent", COMMON, Material.WRITABLE_BOOK, "<gray>Nach einem Assist oder Kill machst du 8 s lang 12 % mehr Schaden.", "kampf"); }
        @Override public void onAssist(Player victim) { buff(StatType.DAMAGE, 0.12, 160); }
        @Override public void onKill(Player victim) { buff(StatType.DAMAGE, 0.12, 160); }
    }

    static final class Abroller extends ArenaMutation {
        Abroller() { super("abroller", "Abroller", COMMON, Material.HAY_BLOCK, "<gray>Halber Sturzschaden, und nach einem Sturz bist du 3 s lang 25 % schneller.", "bewegung"); }
        @Override public void onDamaged(DamageInfo i) { if (Checks.isFall(i)) { i.multiplyDamage(0.5); buff(StatType.MOVE_SPEED, 0.25, 60); } }
    }

    static final class LetzteReserve extends ArenaMutation {
        LetzteReserve() { super("letzte-reserve", "Letzte Reserve", COMMON, Material.BAKED_POTATO, "<gray>Unter 30 % Leben: 12 % schneller und 8 % Ausweichen.", "bewegung", "verteidigung"); }
        @Override public void onTick(int tick) { toggle("low", healthPct() < 0.3, StatType.MOVE_SPEED, 0.12, StatType.DODGE_CHANCE, 0.08); }
    }
}
