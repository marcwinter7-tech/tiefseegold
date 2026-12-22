package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import de.marc.arena.arena.spezial.SpecialScene;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Die Ereignisse der fünf Special-Arenen: Sog, Fontäne (Blasloch), Tunnel, Glockenschlag und Zorn des Titanen. */
public final class SpecialEvent extends ArenaEvent {

    private static final NamespacedKey KEY = new NamespacedKey("mutationsarena", "sog");
    private final String id;
    private final int warn, act;
    private final SpecialScene scene;
    private final Set<UUID> touched = new HashSet<>(), hit = new HashSet<>();
    private final Set<String> flags = new HashSet<>();
    private final List<Location> spots = new ArrayList<>();
    private final List<BlockDisplay> gate = new ArrayList<>();

    public SpecialEvent(SlotInstance arena, String id) {
        super(arena);
        this.id = id;
        scene = arena.scene();
        warn = switch (id) { case "sog" -> 30; case "tunnel" -> 60; default -> 40; };
        act = switch (id) { case "sog" -> 200; case "blasloch" -> 130; case "tunnel" -> 230; case "glockenschlag" -> 300; default -> 200; };
        present(id, warn, act);
    }

    @Override
    protected boolean step(int t) {
        int s = t - warn;
        switch (id) {
            case "sog" -> suction(s);
            case "blasloch" -> spout(t);
            case "tunnel" -> tunnel(t, s);
            case "glockenschlag" -> bell(s);
            default -> wrath(t);
        }
        if (s >= act) { restore(); return false; }
        return true;
    }

    private void sound(Location at, Sound sound, float vol, float pitch) {
        for (Player p : arena.viewers()) p.playSound(at == null ? p.getLocation() : at, sound, vol, pitch);
    }

    // ------------------------------------------------------------------ Ereignishorizont

    private void suction(int s) {
        if (s < 0) return;
        if (s == 0) {
            if (scene != null) scene.suction(true);
            sound(null, Sound.BLOCK_PORTAL_TRIGGER, .5f, .5f);
        }
        for (Player p : arena.fighters()) {
            AttributeInstance g = p.getAttribute(Attribute.GRAVITY);
            if (g != null && g.getModifier(KEY) == null) {
                g.addTransientModifier(new AttributeModifier(KEY, -.5, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
                touched.add(p.getUniqueId());
            }
            p.setFallDistance(0);
            // in der Luft stärker als am Boden, Schleichen hält fest
            if (s % 2 == 0) {
                double k = p.isSneaking() ? .012 : ((org.bukkit.entity.Entity) p).isOnGround() ? .05 : .028;
                // zum Rand hin schwächer: wer einfach stehen bleibt, fällt nicht ins Loch
                double z = p.getLocation().getZ() - arena.center().getZ();
                k *= Math.max(((org.bukkit.entity.Entity) p).isOnGround() ? 0 : .25, Math.min(1, (z + 17) / 10));
                p.setVelocity(p.getVelocity().add(new Vector(0, 0, -k)));
            }
        }
        if (s % 2 == 0) for (Player p : arena.viewers()) for (int i = 0; i < 4; i++)
            p.spawnParticle(Particle.END_ROD, p.getLocation().add(arena.random.nextDouble() * 20 - 10, arena.random.nextDouble() * 6, arena.random.nextDouble() * 20 - 6), 0, 0, .12, -1, .5);
    }

    // ------------------------------------------------------------------ Himmelswal

    private void spout(int t) {
        int wave = t % 45;
        if (wave == 0 && t < warn + act - 60) {
            spots.clear();
            spots.add(arena.rel(.5, 0, -1.5));   // Mosaik in der Mitte = Blasloch
            for (Location l : targets(1, 1, 3)) if (l.distanceSquared(spots.get(0)) > 25) spots.add(l);
            hit.clear();
        }
        for (Location l : spots) {
            if (wave < 38) {
                if (wave % 3 == 0) { ring(l, 2.4, Particle.SPLASH, 18); arena.particle(Particle.BUBBLE_POP, l.clone().add(0, .2, 0), 6, 1.1, .1, 1.1, .02); }
                if (wave == 20) sound(l, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, .9f, .7f);
            } else {
                if (wave == 38) { sound(l, Sound.ENTITY_GENERIC_SPLASH, 1f, .6f); sound(l, Sound.ENTITY_DOLPHIN_SPLASH, 1f, .6f); }
                for (int y = 0; y < 12; y += 2) arena.particle(Particle.CLOUD, l.clone().add(0, y, 0), 5, .5, .8, .5, .03);
                arena.particle(Particle.SPLASH, l.clone().add(0, 5, 0), 40, 1.2, 4, 1.2, .2);
                for (Player p : arena.fighters()) if (near(p, l, 2.5, 1.5, 4) && hit.add(p.getUniqueId())) {
                    p.setVelocity(p.getVelocity().setY(1.45));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 70, 0, false, false, false));
                }
            }
        }
    }

    // ------------------------------------------------------------------ Mitternachtsexpress

    /** Balkenunterkante 1,55 über dem Dach: Schleichen (1,5) passt darunter. */
    private static final double BEAM = 1.55, FROM = -96, TO = 80;
    private static final int RUN = 44, EVERY = 56;

    private void tunnel(int t, int s) {
        if (t == 0 || t == 28) for (Player p : arena.viewers()) p.playSound(p, Sound.ENTITY_GHAST_SCREAM, .25f, 1.9f);
        if (t == 0 || t == 28) sound(null, Sound.BLOCK_BELL_USE, .8f, 1.6f);
        if (s < 0) return;
        int k = s % EVERY;
        if (k == 0 && s <= act - EVERY) {
            hit.clear();
            for (BlockDisplay d : gate) d.remove();
            gate.clear();
            part(Material.DARK_OAK_LOG, -14, BEAM, 28, .9f);
            part(Material.STONE_BRICKS, -14, BEAM + .9, 28, 1.4f);
            part(Material.STONE_BRICKS, -16, -9, 2, 12.9f);
            part(Material.STONE_BRICKS, 14, -9, 2, 12.9f);
            part(Material.OCHRE_FROGLIGHT, -7, BEAM + .05, .8f, .8f);
            part(Material.OCHRE_FROGLIGHT, 6.2, BEAM + .05, .8f, .8f);
        }
        if (gate.isEmpty()) return;
        if (k == 2) for (BlockDisplay d : gate) {
            Transformation o = d.getTransformation();
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(RUN);
            d.setTransformation(new Transformation(new Vector3f(o.getTranslation()).add(0, 0, (float) (TO - FROM)), o.getLeftRotation(), o.getScale(), o.getRightRotation()));
        }
        double z0 = FROM + (TO - FROM) * (k - 3) / RUN, z1 = FROM + (TO - FROM) * (k - 1.5) / RUN;
        for (Player p : arena.fighters()) {
            double z = p.getLocation().getZ() - arena.rel(0, 0, 0).getZ(), feet = p.getLocation().getY() - arena.rel(0, 0, 0).getY();
            if (z < z0 - .6 || z > z1 + .6) continue;
            if (hit.add(p.getUniqueId())) {
                p.playSound(p, Sound.ENTITY_PLAYER_ATTACK_SWEEP, .8f, .5f);
                if (feet + p.getHeight() > BEAM && feet < BEAM + 2.3 && Math.abs(p.getLocation().getX() - arena.rel(0, 0, 0).getX()) < 14) {
                    p.damage(6.0);
                    p.setVelocity(new Vector(0, .3, .5));
                    p.playSound(p, Sound.BLOCK_ANVIL_LAND, .5f, .8f);
                }
            }
        }
        if (k == RUN + 4) { for (BlockDisplay d : gate) d.remove(); gate.clear(); }
    }

    private void part(Material m, double x, double y, float w, float h) {
        Location l = arena.rel(0, 0, 0);
        BlockDisplay d = arena.world().spawn(l, BlockDisplay.class, e -> {
            e.setBlock(m.createBlockData());
            e.setPersistent(false);
            e.setViewRange(6);
            e.setBrightness(new org.bukkit.entity.Display.Brightness(m == Material.OCHRE_FROGLIGHT ? 15 : 9, 0));
            e.setTransformation(new Transformation(new Vector3f((float) x, (float) y, (float) FROM), new Quaternionf(), new Vector3f(w, h, 1.2f), new Quaternionf()));
        });
        arena.trackEntity(d);
        gate.add(d);
    }

    // ------------------------------------------------------------------ Blutmond-Kathedrale

    private static final double LIGHT = 3.6;

    private void bell(int s) {
        if (s < 0) { if (s % 20 == 0) sound(null, Sound.BLOCK_BELL_RESONATE, .7f, .6f); return; }
        if (s % 100 == 0 && s < act) {
            sound(null, Sound.BLOCK_BELL_USE, 1f, .5f);
            sound(null, Sound.BLOCK_BELL_RESONATE, .9f, .5f);
            spots.clear();
            spots.add(ground(arena.rel(.5, 1, .5)));
            for (int i = 0; i < 12 && spots.size() < 3; i++) {
                Location l = arena.randomPointInRing();
                boolean free = true;
                for (Location o : spots) if (o.distanceSquared(l) < 64) free = false;
                if (free) spots.add(l);
            }
            if (scene != null) for (Location l : spots) scene.beam("kath_strahl", l, 6.5, 34, 98);
        }
        if (s % 4 == 0) for (Location l : spots) {
            ring(l, LIGHT, Particle.DUST, 26, new Particle.DustOptions(Color.fromRGB(255, 70, 60), 1.3f));
            arena.particle(Particle.CRIMSON_SPORE, l.clone().add(0, 1.5, 0), 6, 1.8, 1, 1.8, 0);
        }
        for (Player p : arena.fighters()) {
            boolean in = false;
            for (Location l : spots) if (near(p, l, LIGHT, 2, 6)) in = true;
            String f = "mondlicht:" + p.getUniqueId();
            if (in == arena.hasFlag(f)) continue;
            arena.setFlag(f, in);
            flags.add(f);
            if (in) {
                p.sendActionBar(net.kyori.adventure.text.Component.text("Im Mondlicht: +25 % Schaden – für dich und gegen dich", meta().color()));
                p.playSound(p, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, .8f, .7f);
            }
        }
    }

    // ------------------------------------------------------------------ Hände des Titanen

    private void wrath(int t) {
        int wave = t % 55;
        if (wave == 0 && t <= warn + act - 55) {
            spots.clear();
            List<Player> f = arena.fighters();
            Location l = f.isEmpty() || arena.random.nextInt(5) == 0 ? arena.randomPointInRing() : ground(f.get(arena.random.nextInt(f.size())).getLocation());
            spots.add(l);
            if (scene != null) scene.lookAt(l, 52);
            sound(l, Sound.BLOCK_BEACON_POWER_SELECT, .9f, .5f);
        }
        if (spots.isEmpty()) return;
        Location l = spots.get(0);
        if (wave < 40) {
            if (wave % 2 == 0) {
                ring(l, 3.4, Particle.DUST, 30, new Particle.DustOptions(Color.fromRGB(110, 235, 200), 1.5f));
                ring(l, 3.4 * (1 - wave / 40.0), Particle.DUST, 14, new Particle.DustOptions(Color.fromRGB(230, 255, 245), 1.2f));
                // Blick des Titanen: Funken laufen von den Augen zum Ziel
                if (scene != null) {
                    Location e = scene.eyes();
                    Vector d = l.toVector().subtract(e.toVector()).multiply(wave / 40.0);
                    arena.particle(Particle.END_ROD, e.add(d), 6, .5, .5, .5, .01);
                }
            }
        } else if (wave == 40) {
            if (scene != null) scene.beam("titan_strahl", l, 6, 44, 12);
            sound(l, Sound.ENTITY_WARDEN_SONIC_BOOM, .9f, .8f);
            sound(l, Sound.ENTITY_GENERIC_EXPLODE, .7f, .7f);
            arena.particle(Particle.EXPLOSION, l.clone().add(0, .5, 0), 5, 1.4, .3, 1.4, 0);
            for (Player p : arena.fighters()) if (near(p, l, 3.5, 2, 5)) { p.damage(7.0); knock(p, l, .7, .45); }
        }
    }

    // ------------------------------------------------------------------

    @Override
    public void restore() {
        if (scene != null) scene.suction(false);
        for (UUID u : touched) {
            Player p = Bukkit.getPlayer(u);
            AttributeInstance g = p == null ? null : p.getAttribute(Attribute.GRAVITY);
            if (g != null) g.removeModifier(KEY);
        }
        touched.clear();
        for (String f : flags) arena.setFlag(f, false);
        flags.clear();
        for (BlockDisplay d : gate) d.remove();
        gate.clear();
    }
}
