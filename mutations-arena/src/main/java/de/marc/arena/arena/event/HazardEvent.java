package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Arena-Ereignisse der neueren Arenen in einer Klasse: Warnphase mit Partikeln, dann eine kurze Wirkung.
 * Alle wirken nur über Partikel, Töne, Effekte, Rückstoß und Schaden – keine Blockänderungen, daher nichts
 * wiederherzustellen.
 */
public final class HazardEvent extends ArenaEvent {

    private final String kind;
    private final int warn, act;
    private final List<Location> spots;
    private final Vector dir;
    private final Set<UUID> done = new HashSet<>();
    private Location gold;

    public HazardEvent(SlotInstance arena, String kind) {
        super(arena);
        this.kind = kind;
        double a = arena.random.nextDouble() * Math.PI * 2;
        this.dir = new Vector(Math.cos(a), 0, Math.sin(a));
        switch (kind) {
            case "sandsturm" -> { warn = 60; act = 200; spots = List.of(); }
            case "fluch" -> { warn = 50; act = 140; spots = marks("sarkophag", 4); }
            case "kanonen" -> { warn = 40; act = 120; spots = targets(2, 3, 4.0); }
            case "flut" -> { warn = 60; act = 220; spots = List.of(); }
            case "goldader" -> { warn = 20; act = 300; spots = marks("erz", 1); }
            case "grubengas" -> { warn = 50; act = 200; spots = targets(0, 2, 0); }
            case "giesskanne" -> { warn = 50; act = 80; spots = List.of(); }
            case "rasenmaeher" -> { warn = 60; act = 40; spots = List.of(); }
            case "pollen" -> { warn = 40; act = 220; spots = List.of(); }
            case "ueberlastung" -> { warn = 40; act = 140; spots = targets(1, 3, 3.0); }
            case "kolben" -> { warn = 40; act = 30; spots = targets(1, 2, 2.5); }
            case "dampf" -> { warn = 40; act = 160; spots = marks("ventil", 4); }
            case "regenbogen" -> { warn = 40; act = 200; spots = List.of(); }
            case "sternschnuppen" -> { warn = 30; act = 200; spots = targets(0, 5, 0); }
            case "baerenfalle" -> { warn = 50; act = 40; spots = targets(1, 3, 3.0); }
            case "giftgas" -> { warn = 80; act = 200; spots = List.of(); }
            default -> { warn = 1; act = 1; spots = List.of(); }
        }
        if (kind.equals("goldader") && !spots.isEmpty()) gold = spots.get(0);
        present(kind, warn, act);
        sound(kind.equals("regenbogen") || kind.equals("sternschnuppen") ? Sound.BLOCK_AMETHYST_BLOCK_CHIME : Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.7f);
    }

    /** Marker der Arena (zufällige Auswahl im Ring), sonst zufällige Punkte. */
    private List<Location> marks(String name, int n) {
        List<int[]> m = new ArrayList<>(arena.built().marker(name));
        java.util.Collections.shuffle(m, arena.random);
        List<Location> out = new ArrayList<>();
        for (int[] p : m) {
            Location l = arena.rel(p[0] + 0.5, p[1], p[2] + 0.5);
            if (arena.insideRing(l)) out.add(l);
            if (out.size() >= n) break;
        }
        while (out.size() < n) out.add(arena.randomPointInRing());
        return out;
    }

    private void sound(Sound s, float vol, float pitch) {
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), s, vol, pitch);
    }

    private static Particle.DustOptions dust(int rgb, float size) { return new Particle.DustOptions(Color.fromRGB(rgb), size); }

    @Override
    protected boolean step(int t) {
        boolean warning = t < warn;
        int k = t - warn;
        switch (kind) {
            case "sandsturm" -> {
                for (Player p : arena.viewers()) {
                    Location l = p.getLocation().add(0, 1, 0);
                    if (t % 2 == 0) p.spawnParticle(Particle.DUST, l, warning ? 6 : 40, 6, 2, 6, 0, dust(0xD9B26A, 2.2f));
                }
                if (!warning) {
                    if (t % 3 == 0) for (Player p : arena.fighters()) {
                        double f = p.isSneaking() ? 0.015 : 0.07;
                        p.setVelocity(p.getVelocity().add(dir.clone().multiply(f)));
                    }
                    if (k % 40 == 0) sound(Sound.ITEM_ELYTRA_FLYING, 0.5f, 0.6f);
                }
            }
            case "fluch" -> {
                for (Location s : spots) {
                    if (t % 3 == 0) arena.particle(Particle.SOUL, s.clone().add(0, 1, 0), warning ? 2 : 6, 0.4, 0.6, 0.4, 0.02);
                    if (t % 4 == 0) ring(s, 2.5, Particle.SCULK_SOUL, 10);
                }
                if (k == 0) {
                    sound(Sound.ENTITY_WITHER_AMBIENT, 0.6f, 0.6f);
                    for (Player p : arena.fighters()) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, act, 1, false, true, true));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, act, 1, false, true, true));
                    }
                }
            }
            case "kanonen" -> {
                for (int i = 0; i < spots.size(); i++) {
                    Location l = spots.get(i);
                    int impact = warn + i * 14;
                    if (t < impact && t % 2 == 0) ring(l, 2.2, Particle.DUST, 14, dust(0xFF5030, 1.1f));
                    if (t == impact - 12) for (Player p : arena.viewers()) p.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.6f);
                    if (t == impact) blast(l, 6.0, 0.9);
                }
                return t <= warn + spots.size() * 14 + 10;
            }
            case "flut" -> {
                double level = arena.center().getY();
                for (Player p : arena.viewers())
                    if (t % 3 == 0) p.spawnParticle(warning ? Particle.DRIPPING_WATER : Particle.SPLASH, p.getLocation(), warning ? 4 : 20, 4, 0.2, 4, 0);
                if (!warning && k % 10 == 0) for (Player p : arena.fighters())
                    if (p.getLocation().getY() < level + 1.2)
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 1, false, false, true));
                if (k == 0) sound(Sound.AMBIENT_UNDERWATER_ENTER, 1f, 0.8f);
            }
            case "goldader" -> {
                if (gold == null) return false;
                if (t % 2 == 0) {
                    arena.particle(Particle.WAX_ON, gold.clone().add(0, 1, 0), 6, 0.6, 0.8, 0.6, 0.05);
                    ring(gold, 1.6, Particle.DUST, 12, dust(0xFFD15C, 1.2f));
                }
                if (!warning) for (Player p : arena.fighters()) {
                    if (near(p, gold, 1.8, 1.5, 3)) {
                        int g = host.giveGold(p, 150, "Goldader");
                        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
                        arena.particle(Particle.TOTEM_OF_UNDYING, gold.clone().add(0, 1, 0), 40, 0.6, 0.8, 0.6, 0.3);
                        if (g >= 0) return false;
                    }
                }
            }
            case "grubengas", "giftgas" -> {
                boolean gas = kind.equals("giftgas");
                double safe = Math.max(6, arena.ringRadius() * 0.35);
                Location c = arena.center();
                if (gas) {
                    if (t % 2 == 0) ring(c, safe, Particle.DUST, 40, dust(0x7FFF3A, 1.3f));
                    if (!warning && t % 2 == 0) for (Player p : arena.viewers())
                        p.spawnParticle(Particle.DUST, p.getLocation().add(0, 1, 0), 18, 5, 1.5, 5, 0, dust(0x6EA83A, 2.4f));
                } else for (Location s : spots) {
                    if (t % 2 == 0) ring(s, 3.5, Particle.DUST, 16, dust(0x8C9A5A, 1.2f));
                    if (!warning && t % 2 == 0) arena.particle(Particle.CAMPFIRE_COSY_SMOKE, s.clone().add(0, 0.5, 0), 3, 2.2, 0.8, 2.2, 0.005);
                }
                if (!warning && k % 20 == 0) for (Player p : arena.fighters()) {
                    boolean hit = gas ? !near(p, c, safe, 4, 6) : spots.stream().anyMatch(s -> near(p, s, 3.5, 2, 4));
                    if (hit) {
                        p.damage(gas ? 2.0 : 1.5);
                        p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 60, 0, false, false, false));
                    }
                }
            }
            case "giesskanne" -> {
                Location from = arena.center().add(dir.clone().multiply(-arena.ringRadius()));
                if (warning && t % 3 == 0) for (Player p : arena.viewers())
                    p.spawnParticle(Particle.FALLING_WATER, p.getLocation().add(0, 6, 0), 20, 5, 1, 5, 0);
                if (!warning) {
                    if (t % 2 == 0) for (Player p : arena.viewers())
                        p.spawnParticle(Particle.SPLASH, p.getLocation().add(0, 2, 0), 60, 4, 2, 4, 0.2);
                    if (k % 4 == 0) for (Player p : arena.fighters()) {
                        p.setVelocity(p.getVelocity().add(dir.clone().multiply(p.isSneaking() ? 0.05 : 0.22)).setY(Math.max(p.getVelocity().getY(), 0.05)));
                    }
                    if (k == 0) for (Player p : arena.viewers()) p.playSound(from, Sound.WEATHER_RAIN_ABOVE, 2f, 0.6f);
                }
            }
            case "rasenmaeher" -> {
                // Streifen quer durch die Arena (Breite 6) in Richtung dir; Warnlinie, dann rauscht die Klinge durch
                Vector side = new Vector(-dir.getZ(), 0, dir.getX());
                Location c = arena.center();
                double off = (arena.random.nextDouble() - 0.5) * 0; // Streifen durch die Mitte
                if (t % 2 == 0) for (double s = -arena.ringRadius(); s <= arena.ringRadius(); s += 1.5)
                    for (int e : new int[]{-3, 3}) {
                        Location l = c.clone().add(dir.clone().multiply(s)).add(side.clone().multiply(e + off));
                        arena.particle(Particle.DUST, ground(l).add(0, 0.15, 0), 1, 0, 0, 0, 0, dust(warning ? 0xFFD15C : 0xFF3A3A, 1.2f));
                    }
                if (!warning) {
                    double pos = -arena.ringRadius() + (k / (double) act) * 2 * arena.ringRadius();
                    Location blade = c.clone().add(side.clone().multiply(0)).add(dir.clone().multiply(pos));
                    arena.particle(Particle.SWEEP_ATTACK, ground(blade).add(0, 0.6, 0), 6, 2.5, 0.2, 2.5, 0);
                    arena.particle(Particle.ITEM, ground(blade).add(0, 0.6, 0), 8, 2.5, 0.3, 2.5, 0.1,
                            new org.bukkit.inventory.ItemStack(org.bukkit.Material.SHORT_GRASS));
                    if (k % 5 == 0) for (Player p : arena.viewers()) p.playSound(blade, Sound.ENTITY_MINECART_RIDING, 0.8f, 1.6f);
                    for (Player p : arena.fighters()) {
                        Vector rel = p.getLocation().toVector().subtract(c.toVector());
                        double along = rel.dot(dir), across = rel.dot(side);
                        if (Math.abs(across) <= 3 && Math.abs(along - pos) < 1.5 && done.add(p.getUniqueId())) {
                            p.damage(5.0);
                            knock(p, blade, 0.9, 0.5);
                        }
                    }
                }
            }
            case "pollen" -> {
                for (Player p : arena.viewers())
                    if (t % 2 == 0) p.spawnParticle(Particle.DUST, p.getLocation().add(0, 1.2, 0), warning ? 5 : 30, 3, 1.5, 3, 0, dust(0xFFE15A, 1.8f));
                if (!warning && k % 30 == 0) for (Player p : arena.fighters()) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 0, false, false, true));
                    if (arena.random.nextInt(3) == 0) {
                        p.playSound(p.getLocation(), Sound.ENTITY_PANDA_SNEEZE, 1f, 1f);
                        knock(p, p.getLocation().add(p.getLocation().getDirection()), 0.35, 0.2);
                    }
                }
            }
            case "ueberlastung" -> {
                for (int i = 0; i < spots.size(); i++) {
                    Location l = spots.get(i);
                    int hit = warn + i * 18;
                    if (t < hit && t % 2 == 0) {
                        ring(l, 1.8, Particle.ELECTRIC_SPARK, 12);
                        arena.particle(Particle.WAX_OFF, l.clone().add(0, 0.5, 0), 2, 0.5, 0.3, 0.5, 0.2);
                    }
                    if (t == hit) {
                        arena.world().strikeLightningEffect(l);
                        for (Player p : arena.fighters()) if (near(p, l, 2.2, 1.5, 4)) { p.damage(6.0); knock(p, l, 0.6, 0.4); }
                    }
                }
                return t <= warn + spots.size() * 18 + 10;
            }
            case "kolben" -> {
                for (Location l : spots) {
                    if (warning && t % 2 == 0) ring(l, 1.6, Particle.DUST, 12, dust(0xC8A060, 1.2f));
                    if (k == 0) {
                        for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_PISTON_EXTEND, 1.2f, 0.8f);
                        arena.particle(Particle.CLOUD, l.clone().add(0, 0.3, 0), 20, 0.8, 0.1, 0.8, 0.05);
                        for (Player p : arena.fighters()) if (near(p, l, 1.8, 1, 2)) {
                            p.setVelocity(p.getVelocity().setY(1.35));
                            p.damage(2.0);
                        }
                    }
                }
            }
            case "dampf" -> {
                for (int i = 0; i < spots.size(); i++) {
                    Location l = spots.get(i);
                    if (t % 3 == 0) arena.particle(warning ? Particle.SMOKE : Particle.CLOUD, l.clone().add(0, 0.5, 0), warning ? 2 : 10, 0.3, 0.8, 0.3, 0.06);
                    int burst = warn + i * 30;
                    if (!warning && (t - burst) % 40 == 0 && t >= burst) {
                        for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_FIRE_EXTINGUISH, 1f, 0.6f);
                        arena.particle(Particle.CLOUD, l.clone().add(0, 1, 0), 60, 1.6, 1.4, 1.6, 0.08);
                        for (Player p : arena.fighters()) if (near(p, l, 3.0, 1.5, 4)) {
                            knock(p, l, 0.9, 0.45);
                            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0, false, false, false));
                            p.damage(1.5);
                        }
                    }
                }
            }
            case "regenbogen" -> {
                int[] cols = {0xFF4D5E, 0xFF9A3A, 0xFFE15A, 0x7FE36B, 0x5EC8FF, 0xC58BFF};
                if (t % 2 == 0) {
                    Location c = arena.center();
                    for (int b = 0; b < cols.length; b++) {
                        double r = arena.ringRadius() * 0.8 - b * 0.7;
                        for (int s = 0; s <= 24; s++) {
                            double a = Math.PI * s / 24;
                            Location l = c.clone().add(dir.clone().multiply(Math.cos(a) * r)).add(0, 4 + Math.sin(a) * r * 0.6, 0);
                            arena.particle(Particle.DUST, l, 1, 0.1, 0.1, 0.1, 0, dust(cols[b], 2.0f));
                        }
                    }
                }
                if (k == 0) {
                    sound(Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
                    for (Player p : arena.fighters()) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, act, 1, false, true, true));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, act, 1, false, true, true));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 0, false, true, true));
                    }
                }
            }
            case "sternschnuppen" -> {
                for (int i = 0; i < spots.size(); i++) {
                    Location l = spots.get(i);
                    int land = warn + i * 30;
                    if (t < land + 60 && t % 2 == 0) ring(l, 1.4, Particle.DUST, 12, dust(0xFFF1B8, 1.2f));
                    if (t > land - 16 && t < land) {
                        double f = (land - t) / 16.0;
                        arena.particle(Particle.END_ROD, l.clone().add(f * 10, f * 20 + 0.5, f * 4), 4, 0.1, 0.1, 0.1, 0);
                    }
                    if (t == land) {
                        arena.particle(Particle.FIREWORK, l.clone().add(0, 0.8, 0), 40, 0.4, 0.4, 0.4, 0.15);
                        for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.5f);
                    }
                    if (t >= land && t < land + 60 && t % 4 == 0) {
                        arena.particle(Particle.END_ROD, l.clone().add(0, 0.6, 0), 2, 0.3, 0.3, 0.3, 0.02);
                        for (Player p : arena.fighters()) if (near(p, l, 1.6, 1, 3) && done.add(p.getUniqueId())) {
                            host.giveGold(p, 40, "Sternschnuppe");
                            p.setHealth(Math.min(p.getHealth() + 4, p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()));
                            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                        }
                    }
                }
                return t <= warn + spots.size() * 30 + 60;
            }
            case "baerenfalle" -> {
                for (Location l : spots) {
                    if (warning && t % 2 == 0) ring(l, 1.5, Particle.DUST, 12, dust(0x9A9A9A, 1.2f));
                    if (k == 0) {
                        for (Player p : arena.viewers()) p.playSound(l, Sound.BLOCK_IRON_TRAPDOOR_CLOSE, 1.4f, 0.5f);
                        arena.particle(Particle.CRIT, l.clone().add(0, 0.3, 0), 20, 0.6, 0.2, 0.6, 0.1);
                        for (Player p : arena.fighters()) if (near(p, l, 1.6, 1, 2)) {
                            p.damage(4.0);
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 6, false, false, true));
                        }
                    }
                }
            }
            default -> { return false; }
        }
        return t < warn + act;
    }

    /** Explosion ohne Blockschaden: Partikel, Ton, Schaden und Rückstoß im Umkreis. */
    private void blast(Location l, double dmg, double push) {
        arena.particle(Particle.EXPLOSION, l.clone().add(0, 1, 0), 4, 0.8, 0.5, 0.8, 0);
        arena.particle(Particle.LARGE_SMOKE, l.clone().add(0, 0.5, 0), 20, 1.0, 0.4, 1.0, 0.05);
        for (Player p : arena.viewers()) p.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);
        for (Player p : arena.fighters()) if (near(p, l, 2.4, 1.5, 3)) { p.damage(dmg); knock(p, l, push, 0.5); }
    }
}
