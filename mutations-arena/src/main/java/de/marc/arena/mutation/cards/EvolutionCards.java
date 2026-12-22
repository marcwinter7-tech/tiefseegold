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

import org.bukkit.entity.Display;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import static de.marc.arena.api.Rarity.EVOLUTION;

/** Evolution (4 Karten): starten schwach und wachsen durch eine Aufgabe in drei Stufen. */
public final class EvolutionCards {

    private EvolutionCards() {}

    public static void register(MutationRegistry r) {
        r.register(Drachenei::new);
        r.register(RostigeKlinge::new);
        r.register(Kokon::new);
        r.register(Saatkorn::new);
    }

    /** Gemeinsames Gerüst: Fortschritt zählt über das ganze Match, Entwicklung mit kurzer Animation im Kampf. */
    abstract static class Evolving extends ArenaMutation {
        protected int stage;
        protected double progress;
        private final double goal1, goal2;
        private final String unit;
        private ItemDisplay pet;

        Evolving(String id, String name, Material icon, String text, double goal1, double goal2, String unit, String... tags) {
            super(id, name, EVOLUTION, icon, text, tags);
            this.goal1 = goal1;
            this.goal2 = goal2;
            this.unit = unit;
        }

        /** Werte der aktuellen Stufe setzen (Quelle "stufe" ist vorher geleert). */
        abstract void apply();
        abstract String stageName();
        /** Begleiter über der Schulter oder null. */
        Material petItem() { return null; }
        float petScale() { return 0.4f; }

        @Override public void onAcquire() { apply(); }

        final void advance(double amount) {
            if (stage >= 2) return;
            progress += amount;
            double goal = stage == 0 ? goal1 : goal2;
            if (progress + 1e-6 < goal) { bar("<#4FE0AE>" + name() + " <white>" + (int) progress + "/" + (int) goal + " <gray>" + unit); return; }
            if (ctx.isCombatPhase() && fighting()) evolve();
        }

        /** Fortschritt aus dem Rundenende: Entwicklung zu Beginn der nächsten Runde zeigen. */
        @Override public void onRoundStart() {
            whenCombat(() -> {
                if (due()) evolve(); else spawnPet();
            });
        }

        private boolean due() { return stage == 0 && progress + 1e-6 >= goal1 || stage == 1 && progress + 1e-6 >= goal2; }

        private void evolve() {
            while (due()) stage++;
            boolean full = healthPct() > 0.99;
            clearBuff("stufe");
            apply();
            refresh();
            if (full) owner.setHealth(maxHealth());
            Showpiece.playEvolved(owner, id(), stage);
            Color c = Color.fromRGB(0x7FF0BD);
            repeat(1, 2, 16, true, i -> Fx.helix(loc(), 0.9, 2.2, 6, 1, l -> Fx.dust(l, c, 1.2f, 1, 0)));
            later(34, () -> {
                Fx.particle(Fx.center(owner), Particle.TOTEM_OF_UNDYING, 60, 0.4, 0.5);
                Fx.sound(loc(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.8f);
                bar("<gradient:#D6FFE9:#4FE0AE:#FFE07A><bold>" + stageName() + "!");
                spawnPet();
            });
        }

        private void spawnPet() {
            if (pet != null && pet.isValid()) pet.remove();
            pet = null;
            Material m = petItem();
            if (m == null || !fighting()) return;
            float s = petScale();
            pet = world().spawn(petPos(), ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(new ItemStack(m));
                d.setTeleportDuration(6);
                d.setBillboard(Display.Billboard.FIXED);
                d.setBrightness(new Display.Brightness(13, 13));
                d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
            });
            ctx.registerTemporary(pet);
        }

        protected final Location petPos() {
            Location l = loc();
            double yaw = Math.toRadians(l.getYaw());
            // rechts hinter der Schulter, außerhalb des eigenen Blickfelds
            return l.clone().add(-Math.cos(yaw) * 0.8 + Math.sin(yaw) * 0.5, 1.75 + Math.sin(System.currentTimeMillis() / 400.0) * 0.12, -Math.sin(yaw) * 0.8 - Math.cos(yaw) * 0.5);
        }

        protected final Location petLoc() { return pet != null && pet.isValid() ? pet.getLocation() : petPos(); }

        @Override public void onTick(int tick) {
            if (pet != null && pet.isValid() && pet.getWorld() == world()) {
                Location p = petPos();
                p.setPitch(0);
                pet.teleport(p);
            }
            stageTick(tick);
        }

        void stageTick(int tick) {}

        @Override public void onDeath(Player killer) { if (pet != null) { pet.remove(); pet = null; } }
        @Override public void onRemove() { if (pet != null) { pet.remove(); pet = null; } super.onRemove(); }
    }

    static final class Drachenei extends Evolving {
        Drachenei() {
            super("drachenei", "Drachenei", Material.DRAGON_EGG,
                    "<gray>Ei: +2 Leben. <#7FF0BD>3 Kills:</#7FF0BD> Babydrache, beißt alle 3 s für <red>1</red>. <#7FF0BD>6 Kills:</#7FF0BD> Feuerdrache, speit alle 4 s Feuer für <red>3</red>.",
                    3, 6, "Kills", "kampf");
        }
        @Override void apply() { subStat("stufe", StatType.MAX_HEALTH, 2); }
        @Override String stageName() { return stage == 1 ? "Babydrache" : "Feuerdrache"; }
        @Override Material petItem() { return stage == 0 ? Material.DRAGON_EGG : Material.DRAGON_HEAD; }
        @Override float petScale() { return stage == 0 ? 0.35f : stage == 1 ? 0.45f : 0.8f; }
        @Override public void onKill(Player victim) { advance(1); }
        @Override void stageTick(int tick) {
            if (stage == 1 && tick % 60 == 0) {
                LivingEntity t = nearest(7);
                if (t == null) return;
                hurt(t, 1);
                Fx.line(petLoc(), Fx.center(t), 0.5, l -> Fx.particle(l, Particle.PORTAL, 2, 0.05, 0.1));
                Fx.sound(t.getLocation(), Sound.ENTITY_FOX_BITE, 0.8f, 1.3f);
            } else if (stage == 2 && tick % 80 == 0) {
                LivingEntity t = nearest(9);
                if (t == null || !owner.hasLineOfSight(t)) return;
                Fx.sound(petLoc(), Sound.ENTITY_ENDER_DRAGON_SHOOT, 0.7f, 1.5f);
                Fx.line(petLoc(), Fx.center(t), 0.35, l -> Fx.particle(l, Particle.FLAME, 3, 0.12, 0.02));
                hurt(t, 3);
                t.setFireTicks(Math.max(t.getFireTicks(), 20));
            }
        }
    }

    static final class RostigeKlinge extends Evolving {
        RostigeKlinge() {
            super("rostige-klinge", "Rostige Klinge", Material.IRON_SWORD,
                    "<gray>Rostig: <red>+3 %</red> Schaden. <#7FF0BD>2 Rundensiege:</#7FF0BD> geschärft, <red>+10 %</red>. <#7FF0BD>5 Rundensiege:</#7FF0BD> lodernd, <red>+18 %</red> und setzt in Brand.",
                    2, 5, "Rundensiege", "kampf");
        }
        @Override void apply() { subStat("stufe", StatType.DAMAGE, new double[]{0.03, 0.10, 0.18}[stage]); }
        @Override String stageName() { return stage == 1 ? "Geschärfte Klinge" : "Lodernde Klinge"; }
        @Override protected void roundEnd(boolean won) { if (won) advance(1); }
        @Override public void onAttack(DamageInfo i) {
            if (stage < 2 || !i.isMelee()) return;
            i.victim().setFireTicks(Math.max(i.victim().getFireTicks(), 60));
            Fx.particle(Fx.center(i.victim()), Particle.FLAME, 10, 0.3, 0.05);
        }
    }

    static final class Kokon extends Evolving {
        private long last;
        Kokon() {
            super("kokon", "Kokon", Material.COBWEB,
                    "<gray>Kokon: <green>8 %</green> weniger Schaden, 5 % langsamer. <#7FF0BD>4 Runden:</#7FF0BD> Falter, <aqua>10 %</aqua> schneller. <#7FF0BD>8 Runden:</#7FF0BD> Königsfalter, dazu ein Doppelsprung (Schleichen in der Luft).",
                    4, 8, "Runden", "bewegung", "verteidigung");
        }
        @Override void apply() {
            subStat("stufe", StatType.DAMAGE_REDUCTION, 0.08);
            subStat("stufe", StatType.MOVE_SPEED, stage == 0 ? -0.05 : 0.10);
        }
        @Override String stageName() { return stage == 1 ? "Falter" : "Königsfalter"; }
        @Override protected void roundEnd(boolean won) { advance(1); }
        @Override void stageTick(int tick) {
            if (stage > 0 && tick % 10 == 0) Fx.dust(loc().add(0, 1.4, 0), Color.fromRGB(stage == 1 ? 0xD6FFE9 : 0xFFE07A), 1f, 2, 0.4);
        }
        @Override public void onSneak(boolean sneaking) {
            long now = System.currentTimeMillis();
            if (stage < 2 || !sneaking || now - last < 2500 || !Checks.airborne(owner)) return;
            last = now;
            Vector v = loc().getDirection().setY(0);
            v = v.lengthSquared() < 0.01 ? new Vector() : v.normalize().multiply(0.45);
            owner.setVelocity(v.setY(0.68));
            owner.setFallDistance(0);
            Fx.dust(loc().add(0, 0.8, 0), Color.fromRGB(0xFFE07A), 1.6f, 30, 0.6);
            Fx.sound(loc(), Sound.ITEM_ELYTRA_FLYING, 0.25f, 2f);
            Fx.sound(loc(), Sound.ENTITY_BREEZE_JUMP, 0.8f, 1.2f);
        }
    }

    static final class Saatkorn extends Evolving {
        Saatkorn() {
            super("saatkorn", "Saatkorn", Material.WHEAT_SEEDS,
                    "<gray>Heilt <green>1</green> Leben alle 8 s. <#7FF0BD>30 geheilt:</#7FF0BD> Spross, alle 5 s. <#7FF0BD>90 geheilt:</#7FF0BD> Weltenbaum, alle 3 s, auch deinen Partner.",
                    30, 90, "geheilt", "heilung");
        }
        @Override void apply() {}
        @Override String stageName() { return stage == 1 ? "Spross" : "Weltenbaum"; }
        @Override Material petItem() { return new Material[]{Material.WHEAT_SEEDS, Material.OAK_SAPLING, Material.FLOWERING_AZALEA}[stage]; }
        @Override void stageTick(int tick) {
            int every = new int[]{160, 100, 60}[stage];
            if (tick == 0 || tick % every != 0) return;
            double h = heal(1);
            if (stage == 2) for (Player a : allies()) h += ctx.heal(a, 1);
            if (h <= 0) return;
            Fx.particle(loc().add(0, 1, 0), Particle.HAPPY_VILLAGER, 8, 0.5, 0);
            advance(h);
        }
    }
}
