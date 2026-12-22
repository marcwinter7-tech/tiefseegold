package de.marc.arena.game.cosmetic;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/** Die aufwendigen Cosmetics (Meteor, Schwarzes Loch, Engelsflügel, Planeten …). Alles nur Optik, nichts trifft jemanden. */
final class CosmeticShow {

    private static final float PI = (float) Math.PI;
    private final JavaPlugin plugin;
    /** Noch sichtbare Displays – werden beim Abschalten sicher entfernt. */
    private final Set<Entity> live = new HashSet<>();

    CosmeticShow(JavaPlugin plugin) { this.plugin = plugin; }

    void shutdown() {
        for (Entity e : live) if (e.isValid()) e.remove();
        live.clear();
    }

    // ------------------------------------------------------------------ Hilfen

    private void run(int n, int every, IntConsumer body, List<? extends Entity> cleanup) {
        final int[] k = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (k[0] >= n) {
                task.cancel();
                for (Entity e : cleanup) { live.remove(e); e.remove(); }
                return;
            }
            body.accept(k[0]++);
        }, 0L, every);
    }

    private ItemDisplay item(Location l, Material m) {
        ItemDisplay d = l.getWorld().spawn(l, ItemDisplay.class, e -> {
            e.setItemStack(new ItemStack(m));
            e.setPersistent(false);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.001f, 0.001f, 0.001f), new Quaternionf()));
        });
        live.add(d);
        return d;
    }

    private BlockDisplay block(Location l, Material m) {
        BlockDisplay d = l.getWorld().spawn(l, BlockDisplay.class, e -> {
            e.setBlock(m.createBlockData());
            e.setPersistent(false);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.001f, 0.001f, 0.001f), new Quaternionf()));
        });
        live.add(d);
        return d;
    }

    /** Setzt Lage, Drehung und Größe; Blöcke werden dabei um ihre Mitte gelegt. */
    private static void pose(Display d, Vector3f p, Quaternionf q, Vector3f s, int ticks) {
        Vector3f t = d instanceof BlockDisplay ? q.transform(new Vector3f(s).mul(-0.5f)).add(p) : new Vector3f(p);
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(new Transformation(t, new Quaternionf(q), s, new Quaternionf()));
    }

    private static Vector3f cube(float s) { return new Vector3f(s, s, s); }

    private static void dust(World w, Location l, int rgb, float size) {
        w.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, new Particle.DustOptions(Color.fromRGB(rgb), size));
    }

    private static Location flat(Location at) {
        Location l = at.clone();
        l.setYaw(0);
        l.setPitch(0);
        return l;
    }

    // ------------------------------------------------------------------ Kill-Effekte

    boolean kill(String id, Location where) {
        Location at = flat(where);
        World w = at.getWorld();
        switch (id) {
            case "k_eis" -> {
                List<BlockDisplay> spikes = new ArrayList<>();
                List<Quaternionf> rot = new ArrayList<>();
                for (int i = 0; i < 9; i++) {
                    spikes.add(block(at, i % 3 == 0 ? Material.BLUE_ICE : i % 3 == 1 ? Material.PACKED_ICE : Material.ICE));
                    double a = Math.PI * 2 * i / 9;
                    rot.add(i == 0 ? new Quaternionf() : new Quaternionf().rotateY((float) -a).rotateZ(-0.55f));
                }
                w.playSound(at, Sound.BLOCK_GLASS_PLACE, 1f, 0.6f);
                w.playSound(at, Sound.ENTITY_PLAYER_HURT_FREEZE, 0.8f, 0.8f);
                run(26, 2, k -> {
                    if (k == 1) for (int i = 0; i < spikes.size(); i++) {
                        float h = i == 0 ? 2.9f : 1.5f + (i * 7 % 4) * 0.22f, t = i == 0 ? 0.55f : 0.32f;
                        Vector3f c = rot.get(i).transform(new Vector3f(i == 0 ? 0 : 0.35f, h / 2 - 0.1f, 0));
                        pose(spikes.get(i), c, rot.get(i), new Vector3f(t, h, t), 4 + i % 3);
                    }
                    if (k < 20) w.spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 1, 0), 4, 0.8, 0.8, 0.8, 0.02);
                    if (k == 21) {
                        w.playSound(at, Sound.BLOCK_GLASS_BREAK, 1f, 0.8f);
                        w.spawnParticle(Particle.BLOCK, at.clone().add(0, 1.2, 0), 90, 0.7, 0.9, 0.7, 0.1, Material.PACKED_ICE.createBlockData());
                        w.spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 1.2, 0), 50, 0.4, 0.5, 0.4, 0.18);
                        for (BlockDisplay d : spikes) pose(d, new Vector3f(0, 0.4f, 0), new Quaternionf(), cube(0.001f), 0);
                    }
                }, spikes);
            }
            case "k_meteor" -> {
                List<BlockDisplay> rock = new ArrayList<>();
                Vector3f from = new Vector3f(9, 20, -6);
                for (int i = 0; i < 7; i++) rock.add(block(at, i % 2 == 0 ? Material.MAGMA_BLOCK : i == 3 ? Material.SHROOMLIGHT : Material.BLACKSTONE));
                w.playSound(at, Sound.ITEM_FIRECHARGE_USE, 1f, 0.5f);
                run(30, 1, k -> {
                    float u = Math.min(1, k / 13f);
                    if (k <= 14) {
                        Vector3f p = new Vector3f(from).mul(1 - u * u).add(0, 0.5f, 0);
                        for (int i = 0; i < rock.size(); i++) {
                            Quaternionf q = new Quaternionf().rotateXYZ(k * 0.25f + i, k * 0.2f + i * 2, i);
                            pose(rock.get(i), new Vector3f(p).add(q.transform(new Vector3f(i == 0 ? 0 : 0.35f, 0, 0))), q, cube(i == 0 ? 1.3f : 0.85f), k == 0 ? 0 : 2);
                        }
                        Location t = at.clone().add(p.x, p.y, p.z);
                        w.spawnParticle(Particle.FLAME, t, 10, 0.4, 0.4, 0.4, 0.03);
                        w.spawnParticle(Particle.LARGE_SMOKE, t, 5, 0.4, 0.4, 0.4, 0.02);
                    }
                    if (k == 14) {
                        w.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.9f, 0.8f);
                        w.spawnParticle(Particle.EXPLOSION, at.clone().add(0, 0.6, 0), 4, 0.8, 0.4, 0.8, 0);
                        w.spawnParticle(Particle.LAVA, at.clone().add(0, 0.5, 0), 26, 0.5, 0.2, 0.5, 0);
                        for (int i = 0; i < 40; i++) {
                            double a = Math.PI * 2 * i / 40;
                            w.spawnParticle(Particle.FLAME, at.clone().add(0, 0.2, 0), 0, Math.cos(a), 0.05, Math.sin(a), 0.32);
                        }
                        for (int i = 0; i < rock.size(); i++) {
                            double a = i * 0.9;
                            pose(rock.get(i), new Vector3f((float) Math.cos(a) * 2.2f, 0.1f, (float) Math.sin(a) * 2.2f), new Quaternionf().rotateXYZ(i, i * 2, i), cube(0.3f), 7);
                        }
                    }
                    if (k == 23) for (BlockDisplay d : rock) pose(d, new Vector3f(0, -0.3f, 0), new Quaternionf(), cube(0.001f), 6);
                }, rock);
            }
            case "k_loch" -> {
                List<Display> parts = new ArrayList<>();
                for (int i = 0; i < 3; i++) parts.add(block(at, Material.BLACK_CONCRETE));
                for (int i = 0; i < 14; i++) parts.add(block(at, i % 3 == 0 ? Material.MAGENTA_STAINED_GLASS : i % 3 == 1 ? Material.PURPLE_STAINED_GLASS : Material.CRYING_OBSIDIAN));
                Location c = at.clone().add(0, 1.5, 0);
                w.playSound(at, Sound.BLOCK_PORTAL_TRIGGER, 0.5f, 1.6f);
                run(38, 2, k -> {
                    float s = k < 26 ? 1.25f * Math.min(1, k / 8f) : k < 29 ? 1.25f * (1 - (k - 26) / 3f) : 0.001f;
                    for (int i = 0; i < 3; i++) pose(parts.get(i), new Vector3f(0, 1.5f, 0), new Quaternionf().rotateXYZ(k * 0.09f + i * 0.52f, k * 0.12f + i * 0.52f, i * 0.52f), cube(Math.max(0.001f, s)), 2);
                    for (int i = 3; i < parts.size(); i++) {   // Trümmer kreisen und werden eingesogen
                        double a = i * 0.45 + k * (0.16 + 0.004 * k), r = Math.max(0, (2.5 + i % 4 * 0.25) * (1 - Math.max(0, k - 6) / 21.0));
                        float ps = k >= 27 ? 0.001f : 0.16f + i % 3 * 0.07f;
                        pose(parts.get(i), new Vector3f((float) (Math.cos(a) * r), 1.5f + (float) (Math.sin(a * 0.7 + i) * 0.35 * r), (float) (Math.sin(a) * r)), new Quaternionf().rotateXYZ(k * 0.2f, i, k * 0.1f), cube(ps), k == 0 ? 0 : 2);
                    }
                    if (k < 26) for (int i = 0; i < 8; i++) {
                        double a = Math.random() * Math.PI * 2, r = 2.2 + Math.random();
                        w.spawnParticle(Particle.PORTAL, c, 0, Math.cos(a) * r, Math.random() - 0.5, Math.sin(a) * r, 1);
                    }
                    if (k == 29) {
                        w.playSound(at, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.6f, 1.5f);
                        w.spawnParticle(Particle.SONIC_BOOM, c, 1, 0, 0, 0, 0);
                        for (int i = 0; i < 70; i++) {
                            double a = Math.PI * 2 * i / 70;
                            w.spawnParticle(Particle.DRAGON_BREATH, c, 0, Math.cos(a), 0, Math.sin(a), 0.28, 1.0f);
                        }
                    }
                }, parts);
            }
            case "k_drache" -> {
                ItemDisplay head = item(at, Material.DRAGON_HEAD);
                w.playSound(at, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1.1f);
                run(44, 2, k -> {
                    double a = k * 0.34;
                    float r = k < 34 ? 1.7f : 1.7f * (1 - (k - 34) / 10f), y = 0.4f + k * 0.11f;
                    float s = k < 38 ? 1.7f * Math.min(1, k / 5f) : 0.001f;
                    pose(head, new Vector3f((float) Math.cos(a) * r, y, (float) Math.sin(a) * r), new Quaternionf().rotateY((float) -a + (k < 1 ? 0 : 0)).rotateX(0.35f), cube(Math.max(0.001f, s)), k == 0 ? 0 : 2);
                    for (int i = 0; i < 9; i++) {   // Drachenkörper aus Glut hinter dem Kopf
                        double b = a - 0.16 * (i + 1);
                        Location t = at.clone().add(Math.cos(b) * r, y - 0.05 * (i + 1), Math.sin(b) * r);
                        w.spawnParticle(i % 2 == 0 ? Particle.FLAME : Particle.DRAGON_BREATH, t, 1, 0.05, 0.05, 0.05, 0.0, i % 2 == 0 ? null : 1.0f);
                    }
                    if (k == 37) {
                        Location c = at.clone().add(0, 4.4, 0);
                        w.playSound(at, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 0.9f, 0.9f);
                        for (int i = 0; i < 90; i++) {
                            double q = i * 2.399, z = 1 - 2 * (i + 0.5) / 90, h = Math.sqrt(1 - z * z);
                            w.spawnParticle(Particle.FLAME, c, 0, Math.cos(q) * h, z, Math.sin(q) * h, 0.3);
                        }
                    }
                }, List.of(head));
            }
            case "k_gericht" -> {
                ItemDisplay sword = item(at, Material.GOLDEN_SWORD);
                List<ItemDisplay> all = new ArrayList<>(List.of(sword));
                for (int i = 0; i < 6; i++) all.add(item(at, Material.GOLDEN_SWORD));
                Quaternionf down = new Quaternionf().rotateZ(PI * 0.75f + PI / 2);   // Klinge zeigt nach unten
                w.playSound(at, Sound.BLOCK_BELL_RESONATE, 1f, 1.2f);
                run(40, 2, k -> {
                    float y = k < 9 ? 9f : k == 9 ? 2.4f : 2.4f;
                    float s = k < 8 ? 4.6f * Math.min(1, k / 5f) : k < 34 ? 4.6f : 0.001f;
                    pose(sword, new Vector3f(0, y, 0), new Quaternionf().rotateY(k * 0.03f).mul(down), cube(Math.max(0.001f, s)), k == 0 ? 0 : k == 9 ? 2 : 3);
                    for (int i = 1; i < all.size(); i++) {
                        double a = Math.PI * 2 * i / 6;
                        boolean in = k >= 11 + i;
                        pose(all.get(i), new Vector3f((float) Math.cos(a) * 1.7f, in ? 1.0f : 6f, (float) Math.sin(a) * 1.7f), new Quaternionf().rotateY((float) -a).mul(down), cube(k < 10 || k >= 34 ? 0.001f : 1.7f), k == 0 ? 0 : 2);
                        if (k == 12 + i) w.playSound(at, Sound.BLOCK_ANVIL_LAND, 0.25f, 1.7f);
                    }
                    for (double h = 0; h < 9; h += 0.6) if (k < 32) w.spawnParticle(Particle.END_ROD, at.clone().add(0, h, 0), 1, 0.12, 0.2, 0.12, 0.002);
                    if (k == 10) {
                        w.strikeLightningEffect(at);
                        w.spawnParticle(Particle.FLASH, at.clone().add(0, 1, 0), 1, 0, 0, 0, 0, Color.fromRGB(0xFFF2B0));
                    }
                    if (k > 10 && k < 32) for (int i = 0; i < 20; i++) {
                        double a = Math.PI * 2 * i / 20 + k * 0.08;
                        dust(w, at.clone().add(Math.cos(a) * 2.1, 0.12, Math.sin(a) * 2.1), i % 2 == 0 ? 0xFFD15C : 0xFFF6D0, 1.2f);
                    }
                }, all);
            }
            default -> { return false; }
        }
        return true;
    }

    // ------------------------------------------------------------------ Siegeseffekte

    boolean win(String id, Player p, boolean big) {
        World w = p.getWorld();
        int len = big ? 70 : 28;
        switch (id) {
            case "w_blitz" -> run(len, 2, k -> {
                Location l = flat(p.getLocation());
                for (int i = 0; i < 3; i++) {   // drei Lichtbögen kreisen um den Sieger
                    double a = k * 0.24 + i * Math.PI * 2 / 3;
                    double y = 0;
                    for (int s = 0; s < 9; s++) {
                        y += 0.32;
                        w.spawnParticle(Particle.ELECTRIC_SPARK, l.clone().add(Math.cos(a) * 1.5 + (Math.random() - .5) * .35, y, Math.sin(a) * 1.5 + (Math.random() - .5) * .35), 1, 0, 0, 0, 0);
                    }
                }
                if (k % 14 == 2) {
                    double a = Math.random() * Math.PI * 2;
                    w.strikeLightningEffect(l.clone().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5));
                }
            }, List.of());
            case "w_fluegel" -> {
                w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 0.7f);
                run(len, 2, k -> wings(p, Math.min(1, k / 8.0), 0.16 * Math.sin(k * 0.22)), List.of());
            }
            case "w_tornado" -> {
                w.playSound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 1f, 0.7f);
                run(len, 2, k -> {
                    Location l = flat(p.getLocation());
                    for (int i = 0; i < 26; i++) {
                        double h = i / 26.0 * 5.2, r = 0.7 + h * 0.36, a = k * 0.42 + i * 0.62;
                        for (int s = 0; s < 2; s++)
                            w.spawnParticle(i % 5 == 4 ? Particle.LARGE_SMOKE : Particle.FLAME, l.clone().add(Math.cos(a + s * Math.PI) * r, h, Math.sin(a + s * Math.PI) * r), 1, 0, 0, 0, 0);
                    }
                    if (k % 10 == 0) w.playSound(l, Sound.ITEM_FIRECHARGE_USE, 0.4f, 0.6f);
                }, List.of());
            }
            case "w_kosmos" -> {   // Sonnensystem um den Sieger
                Material[] mat = {Material.MAGMA_BLOCK, Material.SEA_LANTERN, Material.AMETHYST_BLOCK, Material.MOSS_BLOCK, Material.GOLD_BLOCK, Material.BLUE_ICE};
                Location base = flat(p.getLocation());
                List<Display> parts = new ArrayList<>();
                for (Material m : mat) parts.add(block(base, m));
                parts.add(block(base, Material.SHROOMLIGHT));
                parts.add(block(base, Material.OCHRE_FROGLIGHT));
                w.playSound(base, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.4f);
                run(len, 2, k -> {
                    float grow = Math.min(1, k / 8f) * (k > len - 6 ? Math.max(0.001f, (len - 1 - k) / 6f) : 1);
                    Location l = flat(p.getLocation());
                    for (Display d : parts) { d.setTeleportDuration(2); d.teleport(l); }
                    for (int i = 0; i < mat.length; i++) {
                        double r = 1.25 + i * 0.42, a = k * (0.21 - i * 0.022) + i * 1.9, tilt = 0.28 * Math.sin(a + i);
                        pose(parts.get(i), new Vector3f((float) (Math.cos(a) * r * grow), 1.35f + (float) tilt, (float) (Math.sin(a) * r * grow)), new Quaternionf().rotateY(k * 0.15f).rotateX(0.4f), cube(Math.max(0.001f, (0.26f + i % 3 * 0.11f) * grow)), k == 0 ? 0 : 2);
                    }
                    for (int s = 0; s < 2; s++) pose(parts.get(mat.length + s), new Vector3f(0, 3.1f, 0), new Quaternionf().rotateXYZ(k * 0.07f + s, k * 0.1f + s, 0.6f * s), cube(Math.max(0.001f, 0.62f * grow)), k == 0 ? 0 : 2);
                    for (int i = 0; i < 6; i++) w.spawnParticle(Particle.END_ROD, l.clone().add((Math.random() - .5) * 6, Math.random() * 3.4, (Math.random() - .5) * 6), 1, 0, 0, 0, 0);
                }, parts);
            }
            case "w_klingen" -> {   // Klingenkranz: acht Netherit-Schwerter kreisen, richten sich auf und schießen in den Himmel
                Location base = flat(p.getLocation());
                List<ItemDisplay> sw = new ArrayList<>();
                for (int i = 0; i < 8; i++) sw.add(item(base, i % 2 == 0 ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD));
                w.playSound(base, Sound.ITEM_TRIDENT_THUNDER, 0.5f, 1.3f);
                Quaternionf up = new Quaternionf().rotateZ(-PI / 4 + PI / 2);
                run(len, 2, k -> {
                    Location l = flat(p.getLocation());
                    boolean end = k > len - 8;
                    float grow = Math.min(1, k / 6f);
                    for (int i = 0; i < 8; i++) {
                        sw.get(i).setTeleportDuration(2);
                        sw.get(i).teleport(l);
                        double a = k * 0.13 + i * Math.PI / 4;
                        float y = end ? 1.4f + (k - (len - 8)) * 1.6f : 1.35f + (float) Math.sin(k * 0.2 + i * Math.PI / 2) * 0.35f;
                        float lean = end ? 0 : 0.9f * (1 - Math.min(1, k / (len * 0.8f)));
                        pose(sw.get(i), new Vector3f((float) Math.cos(a) * 1.75f * grow, y, (float) Math.sin(a) * 1.75f * grow), new Quaternionf().rotateY((float) -a).rotateZ(-lean).mul(up), cube(Math.max(0.001f, k >= len - 1 ? 0.001f : 1.35f * grow)), k == 0 ? 0 : 2);
                        if (k % 2 == 0) dust(w, l.clone().add(Math.cos(a) * 1.75, y, Math.sin(a) * 1.75), i % 2 == 0 ? 0xB44CFF : 0x4DFFF3, 0.9f);
                    }
                    if (k == len - 7) w.playSound(l, Sound.ITEM_TRIDENT_RIPTIDE_3, 0.7f, 1.2f);
                }, sw);
            }
            default -> { return false; }
        }
        return true;
    }

    /** Flügel aus Lichtstaub hinter dem Spieler (drei Federreihen je Seite). */
    private static void wings(Player p, double open, double flap) {
        Location l = p.getLocation();
        double yaw = Math.toRadians(l.getYaw());
        double bx = Math.sin(yaw), bz = -Math.cos(yaw);              // nach hinten
        double sx = Math.cos(yaw), sz = Math.sin(yaw);
        for (int side = -1; side <= 1; side += 2)
            for (int row = 0; row < 3; row++)
                for (int i = 0; i < 11 - row * 2; i++) {
                    double u = i / 10.0;
                    double out = (0.2 + u * (2.0 - row * 0.35)) * open;
                    double y = 1.35 + Math.sin(u * 2.5) * (0.95 - row * 0.12) - row * 0.38 - u * u * 0.55 + flap * u * 2;
                    double back = 0.32 + u * 0.35 + Math.abs(flap) * u;
                    Location q = l.clone().add(sx * out * side + bx * back, y, sz * out * side + bz * back);
                    dust(p.getWorld(), q, row == 0 ? 0xFFFFFF : row == 1 ? 0xFFF0B8 : 0xFFD15C, 1.05f - row * 0.1f);
                }
    }

    // ------------------------------------------------------------------ Spuren

    boolean trail(String id, Player p, Location at, int tick) {
        World w = at.getWorld();
        Location l = at.clone().add(0, 0.12, 0);
        double yaw = Math.toRadians(at.getYaw()), sx = Math.cos(yaw), sz = Math.sin(yaw);
        switch (id) {
            case "t_frost" -> {
                w.spawnParticle(Particle.SNOWFLAKE, l, 3, 0.3, 0.05, 0.3, 0.005);
                dust(w, l.clone().add((Math.random() - .5) * .7, 0, (Math.random() - .5) * .7), 0xBFEFFF, 1.1f);
            }
            case "t_band" -> {
                int[] c = {0xFF4D5E, 0xFFA13B, 0xFFE14D, 0x5BE07A, 0x4DB8FF, 0xA96BFF};
                for (int i = 0; i < c.length; i++) {
                    double o = (i - 2.5) * 0.17;
                    dust(w, l.clone().add(sx * o, 0.02, sz * o), c[i], 0.95f);
                }
            }
            case "t_donner" -> {
                w.spawnParticle(Particle.ELECTRIC_SPARK, l, 5, 0.3, 0.1, 0.3, 0.12);
                if (tick % 5 == 0) {   // kleiner Zackenblitz am Boden
                    double a = Math.random() * Math.PI * 2, x = 0, z = 0;
                    for (int i = 0; i < 6; i++) {
                        x += Math.cos(a) * 0.2; z += Math.sin(a) * 0.2; a += (Math.random() - .5) * 1.8;
                        dust(w, l.clone().add(x, 0, z), 0xCFE8FF, 0.7f);
                    }
                }
            }
            case "t_leere" -> {
                w.spawnParticle(Particle.REVERSE_PORTAL, l, 6, 0.25, 0.05, 0.25, 0.02);
                for (int i = 0; i < 2; i++) {
                    double a = tick * 0.5 + i * Math.PI;
                    dust(w, l.clone().add(Math.cos(a) * 0.5, 0.05, Math.sin(a) * 0.5), i == 0 ? 0x2A0A4A : 0x8B2BFF, 1.2f);
                }
            }
            case "t_galaxie" -> {   // zwei Sternenarme winden sich um den Läufer
                for (int i = 0; i < 2; i++) {
                    double a = tick * 0.42 + i * Math.PI, y = 0.95 + Math.sin(tick * 0.21) * 0.75;
                    Location q = at.clone().add(Math.cos(a) * 0.75, i == 0 ? y : 1.9 - y, Math.sin(a) * 0.75);
                    dust(w, q, i == 0 ? 0xFF6BD5 : 0x4DFFF3, 1.0f);
                    if (tick % 3 == 0) w.spawnParticle(Particle.END_ROD, q, 1, 0, 0, 0, 0.004);
                }
                dust(w, l.clone().add((Math.random() - .5), 0, (Math.random() - .5)), Math.random() < 0.5 ? 0x8B7BFF : 0xFFFFFF, 0.7f);
            }
            default -> { return false; }
        }
        return true;
    }
}
