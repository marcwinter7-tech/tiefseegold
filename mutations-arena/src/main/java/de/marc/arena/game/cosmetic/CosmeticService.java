package de.marc.arena.game.cosmetic;

import de.marc.arena.game.cosmetic.Cosmetics.Category;
import de.marc.arena.game.cosmetic.Cosmetics.Cosmetic;
import de.marc.arena.game.stats.HallOfFame;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Cosmetics: Auswahl je Kategorie (cosmetics.yml), Freischaltung über die Statistik (stats.yml),
 * Effekte (Kill, Sieg), Spuren beim Laufen und Titel über dem Kopf in der Lobby.
 */
public final class CosmeticService {

    private static CosmeticService instance;

    public static CosmeticService get() { return instance; }

    private final JavaPlugin plugin;
    private final HallOfFame hof;
    private final File file;
    private final YamlConfiguration yaml;
    private final boolean allUnlocked;
    private final Map<UUID, Location> lastPos = new HashMap<>();
    private final Map<UUID, TextDisplay> titles = new HashMap<>();
    /** Wo Titel über dem Kopf erscheinen (Lobby) – vom Spielmodul gesetzt. */
    public Predicate<Player> inLobby = p -> false;
    private int tick;
    private final CosmeticShow show;

    static final int[] PRISM = {0xFF6BD5, 0xFFE14D, 0x7CFF8A, 0x4DFFF3, 0x8B7BFF};

    public CosmeticService(JavaPlugin plugin, HallOfFame hof) {
        this.plugin = plugin;
        this.hof = hof;
        this.file = new File(plugin.getDataFolder(), "cosmetics.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
        this.allUnlocked = plugin.getConfig().getBoolean("kosmetik.alle-freigeschaltet", false);
        instance = this;
        this.show = new CosmeticShow(plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 2L, 2L);
    }

    // ------------------------------------------------------------------ Auswahl / Freischaltung

    public Cosmetics.Stat stat(Player p) { return Cosmetics.Stat.of(hof, p.getUniqueId()); }

    public boolean unlocked(Player p, Cosmetic c) { return allUnlocked || c.req().met(stat(p)); }

    /** Vorschau: überschreibt kurz die Auswahl. */
    private Cosmetic forced;

    /** Zeigt ein Cosmetic, ohne es auszuwählen (Admin-Vorschau: /arena effekt). false = gibt es nicht. */
    public boolean preview(Player p, String id) {
        Cosmetic c = Cosmetics.ALL.stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
        if (c == null || c.cat() == Category.TITLE) return false;
        Location ahead = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(5));
        if (c.cat() == Category.TRAIL) {
            repeat(60, k -> {
                double a = k * 0.12;
                Location l = ahead.clone().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
                l.setYaw((float) Math.toDegrees(a));
                forced(c, () -> trail(p, l));
            });
        } else forced(c, () -> { if (c.cat() == Category.KILL) killEffect(p, ahead); else victoryEffect(p, true); });
        return true;
    }

    private void forced(Cosmetic c, Runnable r) {
        forced = c;
        try { r.run(); } finally { forced = null; }
    }

    public Cosmetic selected(Player p, Category cat) {
        if (forced != null && forced.cat() == cat) return forced;
        Cosmetic c = Cosmetics.byId(yaml.getString("auswahl." + p.getUniqueId() + "." + cat.name().toLowerCase(), ""));
        if (c == null || c.cat() != cat || !unlocked(p, c)) c = Cosmetics.standard(cat);
        return c;
    }

    public void select(Player p, Cosmetic c) {
        if (!unlocked(p, c)) return;
        yaml.set("auswahl." + p.getUniqueId() + "." + c.cat().name().toLowerCase(), c.id());
        save();
        if (c.cat() == Category.TITLE) refreshTitle(p);
    }

    private void save() {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("cosmetics.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ Kill-Effekte

    public void killEffect(Player killer, Location at) {
        if (killer == null || at == null) return;
        Cosmetic c = selected(killer, Category.KILL);
        if (show.kill(c.id(), at)) return;
        Location l = at.clone().add(0, 1, 0);
        var w = l.getWorld();
        switch (c.id()) {
            case "k_herzen" -> {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    w.spawnParticle(Particle.HEART, l.clone().add(Math.cos(a) * 0.9, 0.3, Math.sin(a) * 0.9), 1, 0, 0, 0, 0);
                }
                w.playSound(l, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.2f);
            }
            case "k_gold" -> {
                w.spawnParticle(Particle.ITEM, l, 30, 0.3, 0.4, 0.3, 0.25, new ItemStack(Material.GOLD_NUGGET));
                w.spawnParticle(Particle.WAX_ON, l, 20, 0.5, 0.6, 0.5, 0.1);
                w.playSound(l, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 0.8f);
            }
            case "k_seelen" -> {
                repeat(16, k -> {
                    double a = k * 0.6;
                    w.spawnParticle(Particle.SOUL, l.clone().add(Math.cos(a) * 0.5, k * 0.18, Math.sin(a) * 0.5), 2, 0.05, 0.05, 0.05, 0.01);
                });
                w.playSound(l, Sound.PARTICLE_SOUL_ESCAPE, 1f, 0.8f);
            }
            case "k_blitz" -> {
                w.strikeLightningEffect(at);
                w.spawnParticle(Particle.ELECTRIC_SPARK, l, 40, 0.4, 0.8, 0.4, 0.2);
            }
            case "k_blutmond" -> {
                repeat(12, k -> {
                    for (int i = 0; i < 3; i++) {
                        double a = k * 0.5 + i * 2.1;
                        w.spawnParticle(Particle.DUST, l.clone().add(Math.cos(a) * (1.2 - k * 0.08), k * 0.12, Math.sin(a) * (1.2 - k * 0.08)), 2, 0, 0, 0, 0,
                                new Particle.DustOptions(Color.fromRGB(0xB0102C), 1.5f));
                    }
                });
                w.playSound(l, Sound.BLOCK_BELL_RESONATE, 1f, 0.5f);
            }
            case "k_fluch" -> {
                w.spawnParticle(Particle.DUST, l, 60, 0.7, 0.7, 0.7, 0, new Particle.DustOptions(Color.fromRGB(0x8BFF3A), 1.6f));
                w.spawnParticle(Particle.SQUID_INK, l, 25, 0.4, 0.5, 0.4, 0.03);
                w.spawnParticle(Particle.SOUL, l, 10, 0.4, 0.6, 0.4, 0.02);
                w.playSound(l, Sound.ENTITY_VEX_CHARGE, 1f, 0.6f);
            }
            case "k_prisma" -> {
                for (int i = 0; i < 60; i++) {
                    double a = Math.PI * 2 * i / 60, b = (i % 5) * 0.35;
                    w.spawnParticle(Particle.DUST, l.clone().add(Math.cos(a) * (0.6 + b), (i % 7) * 0.12, Math.sin(a) * (0.6 + b)), 1, 0, 0, 0, 0,
                            new Particle.DustOptions(Color.fromRGB(PRISM[i % PRISM.length]), 1.4f));
                }
                w.spawnParticle(Particle.END_ROD, l, 20, 0.2, 0.2, 0.2, 0.2);
                w.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.4f);
            }
            default -> {   // Funkenregen
                w.spawnParticle(Particle.FIREWORK, l.clone().add(0, 0.6, 0), 40, 0.2, 0.2, 0.2, 0.18);
                w.spawnParticle(Particle.CRIT, l, 20, 0.4, 0.5, 0.4, 0.3);
                w.playSound(l, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1.2f);
            }
        }
    }

    // ------------------------------------------------------------------ Siegeseffekte

    /** big = Siegerpodest (länger, größer), sonst Rundensieg. */
    public void victoryEffect(Player p, boolean big) {
        if (p == null || !p.isOnline()) return;
        Cosmetic c = selected(p, Category.WIN);
        if (show.win(c.id(), p, big)) return;
        int len = big ? 40 : 14;
        switch (c.id()) {
            case "w_konfetti" -> repeat(len, k -> {
                Location l = p.getLocation().add(0, 2.6, 0);
                for (int i = 0; i < 6; i++)
                    p.getWorld().spawnParticle(Particle.DUST, l, 2, 1.2, 0.3, 1.2, 0, new Particle.DustOptions(Color.fromRGB(PRISM[(k + i) % PRISM.length]), 1.1f));
                p.getWorld().spawnParticle(Particle.CHERRY_LEAVES, l, 3, 1.2, 0.3, 1.2, 0);
            });
            case "w_krone" -> repeat(len, k -> {
                Location h = p.getLocation().add(0, 2.35, 0);
                for (int i = 0; i < 10; i++) {
                    double a = Math.PI * 2 * i / 10 + k * 0.1;
                    double up = i % 2 == 0 ? 0.25 : 0;
                    p.getWorld().spawnParticle(Particle.DUST, h.clone().add(Math.cos(a) * 0.38, up, Math.sin(a) * 0.38), 1, 0, 0, 0, 0,
                            new Particle.DustOptions(Color.fromRGB(0xFFD15C), 0.9f));
                }
                if (k == 0) p.getWorld().playSound(h, Sound.ITEM_ARMOR_EQUIP_GOLD, 1f, 1f);
            });
            case "w_drache" -> {
                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.3f);
                repeat(len, k -> p.getWorld().spawnParticle(Particle.DRAGON_BREATH, p.getLocation().add(0, 0.3 + (k % 10) * 0.25, 0), 8, 0.6, 0.2, 0.6, 0.02, 1.0f));
            }
            case "w_regenbogen" -> repeat(len, k -> {
                Location l = p.getLocation();
                for (int i = 0; i < 5; i++) {
                    double a = k * 0.4 + i * Math.PI * 2 / 5;
                    p.getWorld().spawnParticle(Particle.DUST, l.clone().add(Math.cos(a) * 1.1, 0.2 + (k % 12) * 0.18, Math.sin(a) * 1.1), 1, 0, 0, 0, 0,
                            new Particle.DustOptions(Color.fromRGB(PRISM[i]), 1.5f));
                }
            });
            default -> repeat(big ? 5 : 2, k -> firework(p.getLocation().add(0, 2.5, 0), k));
        }
    }

    private void firework(Location l, int k) {
        try {
            Firework fw = l.getWorld().spawn(l, Firework.class, f -> {
                FireworkMeta meta = f.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder().with(k % 2 == 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR)
                        .withColor(Color.fromRGB(PRISM[k % PRISM.length]), Color.ORANGE).withFade(Color.WHITE).trail(true).build());
                meta.setPower(0);
                f.setFireworkMeta(meta);
            });
            fw.detonate();
        } catch (Exception ignored) {}
    }

    /** Führt body(k) für k = 0..n-1 alle 2 Ticks aus. */
    private void repeat(int n, java.util.function.IntConsumer body) {
        final int[] k = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (k[0] >= n) { task.cancel(); return; }
            body.accept(k[0]++);
        }, 0L, 2L);
    }

    // ------------------------------------------------------------------ Spuren + Titel

    private void tickAll() {
        tick++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR) { removeTitle(p); continue; }
            Location now = p.getLocation();
            Location last = lastPos.put(p.getUniqueId(), now);
            boolean moved = last != null && last.getWorld() == now.getWorld() && last.distanceSquared(now) > 0.01;
            if (moved && !p.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY)) trail(p, now);
            if (tick % 10 == 0) refreshTitle(p);
            TextDisplay d = titles.get(p.getUniqueId());
            if (d != null && d.isValid()) d.teleport(now.clone().add(0, 2.25, 0));
        }
    }

    private void trail(Player p, Location at) {
        Cosmetic c = selected(p, Category.TRAIL);
        if (show.trail(c.id(), p, at, tick)) return;
        var w = at.getWorld();
        Location l = at.clone().add(0, 0.15, 0);
        switch (c.id()) {
            case "t_noten" -> { if (tick % 3 == 0) w.spawnParticle(Particle.NOTE, l.clone().add(0, 0.3, 0), 1, 0.2, 0.1, 0.2, (tick % 24) / 24.0); }
            case "t_kirsch" -> w.spawnParticle(Particle.CHERRY_LEAVES, l.clone().add(0, 0.4, 0), 2, 0.25, 0.1, 0.25, 0);
            case "t_flammen" -> w.spawnParticle(Particle.FLAME, l, 2, 0.15, 0.02, 0.15, 0.005);
            case "t_gold" -> {
                w.spawnParticle(Particle.DUST, l, 2, 0.2, 0.05, 0.2, 0, new Particle.DustOptions(Color.fromRGB(0xFFD15C), 0.9f));
                if (tick % 4 == 0) w.spawnParticle(Particle.WAX_ON, l, 1, 0.2, 0.1, 0.2, 0);
            }
            case "t_seelen" -> w.spawnParticle(Particle.SOUL_FIRE_FLAME, l, 1, 0.15, 0.02, 0.15, 0.005);
            case "t_prisma" -> w.spawnParticle(Particle.DUST, l, 2, 0.2, 0.05, 0.2, 0, new Particle.DustOptions(Color.fromRGB(PRISM[tick % PRISM.length]), 1.1f));
            default -> {}
        }
    }

    /** Titel über dem Kopf (nur in der Lobby) und in der Spielerliste. */
    public void refreshTitle(Player p) {
        Cosmetic c = selected(p, Category.TITLE);
        boolean none = c.id().equals("ti_keiner");
        p.playerListName(none ? null : Text.mm("<white>" + p.getName() + " <dark_gray>· <" + c.color() + ">" + c.name()));
        if (none || !inLobby.test(p)) { removeTitle(p); return; }
        TextDisplay d = titles.get(p.getUniqueId());
        if (d == null || !d.isValid()) {
            d = p.getWorld().spawn(p.getLocation().add(0, 2.25, 0), TextDisplay.class, e -> {
                e.setPersistent(false);
                e.setBillboard(Display.Billboard.CENTER);
                e.setTeleportDuration(2);
                e.setShadowed(true);
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setSeeThrough(false);
            });
            titles.put(p.getUniqueId(), d);
            p.hideEntity(plugin, d);   // eigener Titel stört die eigene Sicht nicht
        }
        d.text(Text.mm("<" + c.color() + "><bold>" + c.name()));
    }

    private void removeTitle(Player p) {
        TextDisplay d = titles.remove(p.getUniqueId());
        if (d != null && d.isValid()) d.remove();
    }

    public void quit(Player p) {
        removeTitle(p);
        lastPos.remove(p.getUniqueId());
    }

    public void shutdown() {
        show.shutdown();
        for (TextDisplay d : titles.values()) if (d.isValid()) d.remove();
        titles.clear();
    }
}
