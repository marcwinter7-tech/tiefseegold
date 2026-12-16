package de.marc.arena.game.match;

import de.marc.arena.game.ui.Screen;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Goldhaufen (abgenommenes Design „Goldhaufen“): 5 s Ankündigung mit Bossbar-Countdown und Bodenring,
 * Goldstrahl vom Himmel, der Haufen kracht herunter (Lichtblitz, Schockwelle, Münzen), danach dreht und schwebt
 * das 3D-Modell mit eigener Münze obendrauf, Lichtsäule, Glitzer und Schild. Einsammeln: sofort (drüberlaufen)
 * oder einnehmen (2 s im Ring, Gegner im Ring = umkämpft).
 */
public final class GoldPile {

    private static final int ANNOUNCE = 100, DROP = 10;
    /** Modell, Münze, Schild schweben einen Block über dem Boden (Ring und Einnehm-Zone bleiben am Boden). */
    private static final double LIFT = 1.0;
    private static final TextColor GOLD = TextColor.color(0xFFD15C);
    private static final Color GOLD_C = Color.fromRGB(255, 209, 92);

    private final Bout bout;
    private final Plugin plugin;
    private final Location ground;
    private final Location center;
    private final int amount;
    private final boolean capture;
    private final int captureTicks;

    private final List<Entity> entities = new ArrayList<>();
    private ItemDisplay pile, pileFallback, coin, beam;
    private TextDisplay label;
    private final BossBar bar;
    private final Set<UUID> barViewers = new HashSet<>();

    private int age;
    private boolean landed, collected, gone;
    private Side capSide;
    private int capProgress;
    private boolean contested;

    public GoldPile(Bout bout, Plugin plugin, Location groundLoc, int amount, String mode, int captureTicks) {
        this.bout = bout;
        this.plugin = plugin;
        this.ground = groundLoc.clone();
        this.center = groundLoc.clone().add(0, 0.05, 0);
        this.amount = amount;
        this.capture = "einnehmen".equalsIgnoreCase(mode);
        this.captureTicks = captureTicks;
        this.bar = BossBar.bossBar(Component.text("GOLDHAUFEN ERSCHEINT IN 5", NamedTextColor.WHITE), 0f, BossBar.Color.YELLOW, BossBar.Overlay.NOTCHED_6);
        for (Player p : viewers()) {
            if (Screen.pack(p)) Screen.sound(p, "gold.announce", 1f, 1f);
            else p.playSound(p.getLocation(), Sound.BLOCK_BELL_USE, 1f, 1.4f);
            de.marc.arena.game.util.Chat.send(p, Component.text().append(Screen.pack(p) ? Screen.glyph("chat_coin", null) : Component.text("⛃", GOLD))
                    .append(Component.text(" Ein Goldhaufen erscheint gleich! ", GOLD, TextDecoration.BOLD))
                    .append(Component.text("(+" + amount + " Gold für " + (capture ? "den, der ihn einnimmt" : "den Ersten") + ")", NamedTextColor.GRAY)).build());
        }
    }

    public Bout bout() { return bout; }
    public Location location() { return center; }
    public boolean collected() { return collected; }
    public boolean done() { return gone; }
    public boolean landed() { return landed && !collected; }

    private List<Player> viewers() {
        List<Player> out = new ArrayList<>();
        for (ArenaPlayer ap : bout.participants()) {
            Player p = ap.player();
            if (p != null && p.isOnline() && p.getWorld().equals(center.getWorld())) out.add(p);
        }
        return out;
    }

    private void syncBar() {
        Set<UUID> now = new HashSet<>();
        for (Player p : viewers()) {
            now.add(p.getUniqueId());
            if (barViewers.add(p.getUniqueId())) p.showBossBar(bar);
        }
        for (UUID id : new ArrayList<>(barViewers)) {
            if (now.contains(id)) continue;
            Player p = org.bukkit.Bukkit.getPlayer(id);
            if (p != null) p.hideBossBar(bar);
            barViewers.remove(id);
        }
    }

    private static ItemStack model(Material base, String model) {
        ItemStack st = new ItemStack(base);
        ItemMeta im = st.getItemMeta();
        im.setItemModel(new NamespacedKey("mutationsarena", model));
        st.setItemMeta(im);
        return st;
    }

    private void showFor(Entity e, boolean packOnly) {
        for (Player p : viewers()) {
            boolean pack = Screen.pack(p);
            if (pack == packOnly) p.showEntity(plugin, e);
        }
    }

    // ------------------------------------------------------------------ Ablauf

    /**
     * Ein Takt. @param fighters lebende Kämpfer dieses Duells
     * @return Spieler, der den Haufen gerade bekommen hat, sonst null
     */
    public Player tick(List<ArenaPlayer> fighters) {
        if (gone) return null;
        age++;
        if (age % 10 == 0) syncBar();
        if (age <= ANNOUNCE) { announceTick(); return null; }
        if (age == ANNOUNCE + 1) spawnFalling();
        if (age == ANNOUNCE + 1 + DROP) impact();
        if (!landed) return null;
        if (collected) {
            if (age > collectedAt + 14) remove();
            return null;
        }
        idleTick();
        return capture ? captureTick(fighters) : instantTick(fighters);
    }

    private void announceTick() {
        int left = ANNOUNCE - age;
        bar.progress(Math.min(1f, age / (float) ANNOUNCE));
        if (left % 20 == 0 && left > 0) {
            int s = left / 20;
            bar.name(Component.text("GOLDHAUFEN ERSCHEINT IN " + s, NamedTextColor.WHITE));
            for (Player p : viewers()) if (Screen.pack(p)) Screen.sound(p, s == 1 ? "gold.count1" : "gold.count", 0.9f, 1f);
        }
        if (age % 2 == 0) ringParticles(1.8, 16, GOLD_C, 1.2f);
    }

    private void ringParticles(double r, int n, Color c, float size) {
        Particle.DustOptions d = new Particle.DustOptions(c, size);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + age * 0.05;
            Location l = center.clone().add(Math.cos(a) * r, 0.15, Math.sin(a) * r);
            for (Player p : viewers()) p.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, d);
        }
    }

    private void spawnFalling() {
        Location top = center.clone().add(0, 14 + LIFT, 0);
        // Strahl: Lichtsäule (Pack-Modell, voll hell) – kurz breit, dann schmal
        beam = center.getWorld().spawn(center.clone().add(0, 8 + LIFT, 0), ItemDisplay.class, e -> {
            e.setItemStack(model(Material.GLOWSTONE_DUST, "lichtsaeule"));
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(4f, 16f, 4f), new AxisAngle4f()));
        });
        entities.add(beam);
        showFor(beam, true);
        pile = center.getWorld().spawn(top, ItemDisplay.class, e -> {
            e.setItemStack(model(Material.GOLD_BLOCK, "goldhaufen"));
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.setGlowing(true);
            e.setGlowColorOverride(GOLD_C);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(DROP);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(new Transformation(new Vector3f(0, 0.55f, 0), new AxisAngle4f(), new Vector3f(1.8f, 1.8f, 1.8f), new AxisAngle4f()));
        });
        entities.add(pile);
        showFor(pile, true);
        pileFallback = center.getWorld().spawn(top, ItemDisplay.class, e -> {
            e.setItemStack(new ItemStack(Material.GOLD_BLOCK));
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.setGlowing(true);
            e.setGlowColorOverride(GOLD_C);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(DROP);
            e.setTransformation(new Transformation(new Vector3f(0, 0.5f, 0), new AxisAngle4f(), new Vector3f(0.6f, 0.6f, 0.6f), new AxisAngle4f()));
        });
        entities.add(pileFallback);
        showFor(pileFallback, false);
        org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pile != null && pile.isValid()) pile.teleport(center.clone().add(0, LIFT, 0));
            if (pileFallback != null && pileFallback.isValid()) pileFallback.teleport(center.clone().add(0, 0.4 + LIFT, 0));
        }, 1L);
        for (Player p : viewers()) {
            if (Screen.pack(p)) Screen.sound(p, "gold.beam", 1f, 1f);
            else p.playSound(center, Sound.ENTITY_BREEZE_WIND_BURST, 0.8f, 1.6f);
        }
        bar.progress(1f);
    }

    private void impact() {
        landed = true;
        bar.overlay(BossBar.Overlay.PROGRESS);
        bar.name(barIdle());
        // Strahl wird zur schmalen Lichtsäule
        if (beam != null && beam.isValid()) {
            beam.setInterpolationDelay(0);
            beam.setInterpolationDuration(8);
            beam.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(1.1f, 16f, 1.1f), new AxisAngle4f()));
        }
        Location fx = center.clone().add(0, 0.6 + LIFT, 0);
        for (Player p : viewers()) {
            if (Particle.FLASH.getDataType() == Color.class) p.spawnParticle(Particle.FLASH, fx, 1, 0, 0, 0, 0, Color.fromRGB(255, 236, 170));
            else if (Particle.FLASH.getDataType() == Void.class) p.spawnParticle(Particle.FLASH, fx, 1, 0, 0, 0, 0);
            p.spawnParticle(Particle.EXPLOSION, fx, 2, 0.4, 0.2, 0.4, 0);
            p.spawnParticle(Particle.ITEM, fx, 24, 0.3, 0.3, 0.3, 0.35, new ItemStack(Material.GOLD_NUGGET));
            p.spawnParticle(Particle.WAX_ON, fx, 30, 0.8, 0.5, 0.8, 0.6);
            if (Screen.pack(p)) {
                Screen.sound(p, "gold.impact", 1f, 1f);
                Screen.sound(p, "hud.gold", 0.8f, 1f);
            } else {
                p.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.4f);
                p.playSound(center, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
            }
        }
        // Schockwelle
        for (int k = 1; k <= 4; k++) {
            final double r = k * 0.9;
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> ringParticles(r, (int) (12 + r * 8), Color.fromRGB(255, 236, 160), 1.6f), k * 2L);
        }
        coin = center.getWorld().spawn(center.clone().add(0, 1.45 + LIFT, 0), ItemDisplay.class, e -> {
            e.setItemStack(model(Material.GOLD_NUGGET, "goldmuenze"));
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.setGlowing(true);
            e.setGlowColorOverride(GOLD_C);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(2);
            e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.75f, 0.75f, 0.75f), new AxisAngle4f()));
        });
        entities.add(coin);
        showFor(coin, true);
        label = center.getWorld().spawn(center.clone().add(0, 2.35 + LIFT, 0), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setShadowed(true);
            e.setSeeThrough(true);
            e.text(labelText());
        });
        entities.add(label);
        if (pile != null) pile.setTeleportDuration(3);
        if (pileFallback != null) pileFallback.setTeleportDuration(3);
    }

    private Component barIdle() {
        return Component.text("⛃ GOLDHAUFEN · +" + amount + " Gold " + (capture ? "– einnehmen!" : "für den Ersten"), GOLD);
    }

    private Component labelText() {
        String hint = capture ? (contested ? "UMKÄMPFT!" : "Bleib " + Math.round(captureTicks / 20.0) + " s im Ring!") : "Lauf drüber!";
        return Component.text().append(Component.text("GOLDHAUFEN", GOLD, TextDecoration.BOLD)).append(Component.newline())
                .append(Component.text("+" + amount + " Gold", TextColor.color(0xFFF1B8))).append(Component.newline())
                .append(Component.text(hint, contested ? TextColor.color(0xFF6B6B) : NamedTextColor.GRAY)).build();
    }

    private void idleTick() {
        double bob = Math.sin(age / 9.0) * 0.12;
        float yaw = (age * 2.2f) % 360f;
        if (pile != null && pile.isValid()) {
            Location l = center.clone().add(0, bob + LIFT, 0);
            l.setYaw(yaw);
            pile.teleport(l);
        }
        if (pileFallback != null && pileFallback.isValid()) {
            Location l = center.clone().add(0, 0.4 + bob + LIFT, 0);
            l.setYaw(yaw * 2);
            pileFallback.teleport(l);
        }
        if (coin != null && coin.isValid()) {
            Location l = center.clone().add(0, 1.45 + bob * 1.4 + LIFT, 0);
            l.setYaw((age * 9f) % 360f);
            coin.teleport(l);
        }
        List<Player> v = viewers();
        if (age % 4 == 0) for (Player p : v) {
            p.spawnParticle(Particle.WAX_ON, center.clone().add(0, 0.9 + LIFT, 0), 3, 0.6, 0.5, 0.6, 0.4);
            if (!Screen.pack(p) && age % 10 == 0) for (double y = 0; y < 12; y += 0.8)
                p.spawnParticle(Particle.END_ROD, center.clone().add(0, y, 0), 1, 0.05, 0.1, 0.05, 0);
        }
        if (age % 6 == 0) for (Player p : v) p.spawnParticle(Particle.END_ROD, center.clone().add(0, 0.5 + LIFT, 0), 1, 0.15, 0, 0.15, 0.06);
        if (age % 2 == 0 && capture) ringParticles(1.8, 18, contested ? Color.fromRGB(255, 77, 94) : GOLD_C, 1.1f);
        else if (age % 4 == 0) ringParticles(1.8, 14, GOLD_C, 1.0f);
        if (age % 18 == 0) for (Player p : v) if (Screen.pack(p) && p.getLocation().distanceSquared(center) < 14 * 14) Screen.sound(p, "gold.shimmer", 0.5f, 1f);
    }

    private boolean inRing(Player p) {
        Location l = p.getLocation();
        double dx = l.getX() - center.getX(), dz = l.getZ() - center.getZ();
        return dx * dx + dz * dz <= 1.9 * 1.9 && Math.abs(l.getY() - center.getY()) < 2.2;
    }

    private Player instantTick(List<ArenaPlayer> fighters) {
        if (age % 2 != 0) return null;
        for (ArenaPlayer ap : fighters) {
            Player p = ap.player();
            if (p == null) continue;
            Location l = p.getLocation();
            if (l.getWorld().equals(center.getWorld()) && l.distanceSquared(center.clone().add(0, 0.5, 0)) < 2.6) return collect(p);
        }
        return null;
    }

    private Player captureTick(List<ArenaPlayer> fighters) {
        Set<Side> sides = new HashSet<>();
        Player closest = null;
        double best = 1e9;
        for (ArenaPlayer ap : fighters) {
            Player p = ap.player();
            if (p == null || !inRing(p)) continue;
            sides.add(ap.side());
            double d = p.getLocation().distanceSquared(center);
            if (d < best) { best = d; closest = p; }
        }
        boolean wasContested = contested;
        contested = sides.size() > 1;
        if (contested != wasContested && label != null) label.text(labelText());
        if (sides.size() == 1) {
            Side s = sides.iterator().next();
            if (s != capSide) { capSide = s; capProgress = 0; }
            capProgress++;
            if (capProgress % 4 == 0) {
                float f = capProgress / (float) captureTicks;
                for (Player p : viewers()) if (Screen.pack(p)) Screen.sound(p, "gold.tick." + Math.min(4, (int) (f * 5)), 0.7f, 1f);
            }
        } else if (sides.isEmpty() && capProgress > 0) {
            capProgress = Math.max(0, capProgress - 1);
        }
        if (contested && age % 10 == 0) for (Player p : viewers()) if (Screen.pack(p)) Screen.sound(p, "gold.contested", 0.7f, 1f);
        float f = Math.min(1f, capProgress / (float) captureTicks);
        if (contested) {
            bar.color(BossBar.Color.PINK);
            bar.name(Component.text("UMKÄMPFT! Beide Teams im Ring", TextColor.color(0xFF6B6B), TextDecoration.BOLD));
        } else if (capProgress > 0) {
            bar.color(BossBar.Color.YELLOW);
            bar.name(Component.text("EINNEHMEN · " + Math.round(f * 100) + " %", NamedTextColor.WHITE));
        } else {
            bar.color(BossBar.Color.YELLOW);
            bar.name(barIdle());
        }
        bar.progress(capProgress > 0 ? f : 1f);
        // Fortschritt als heller Bogen im Ring
        if (capProgress > 0 && age % 2 == 0) {
            int n = (int) (24 * f);
            Particle.DustOptions d = new Particle.DustOptions(Color.fromRGB(255, 246, 200), 1.4f);
            for (int i = 0; i <= n; i++) {
                double a = -Math.PI / 2 + Math.PI * 2 * i / 24.0;
                Location l = center.clone().add(Math.cos(a) * 1.8, 0.2, Math.sin(a) * 1.8);
                for (Player p : viewers()) p.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, d);
            }
        }
        if (capProgress >= captureTicks && closest != null) return collect(closest);
        return null;
    }

    private int collectedAt;

    private Player collect(Player p) {
        collected = true;
        collectedAt = age;
        bar.progress(0f);
        hideBar();
        Location fx = center.clone().add(0, 0.8 + LIFT, 0);
        for (ItemDisplay d : new ItemDisplay[]{pile, pileFallback, coin, beam}) {
            if (d == null || !d.isValid()) continue;
            Transformation tr = d.getTransformation();
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(6);
            d.setTransformation(new Transformation(new Vector3f(0, 0.8f, 0), tr.getLeftRotation(), new Vector3f(0.01f, 0.01f, 0.01f), tr.getRightRotation()));
        }
        if (label != null && label.isValid()) label.remove();
        for (Player v : viewers()) {
            v.spawnParticle(Particle.WAX_ON, fx, 40, 0.6, 0.6, 0.6, 1.2);
            v.spawnParticle(Particle.TOTEM_OF_UNDYING, fx, 30, 0.4, 0.6, 0.4, 0.45);
            v.spawnParticle(Particle.ITEM, fx, 20, 0.3, 0.3, 0.3, 0.3, new ItemStack(Material.GOLD_NUGGET));
            boolean mine = v.equals(p);
            if (Screen.pack(v)) {
                if (mine) Screen.sound(v, "hud.gold", 1f, 1f);
                else if (!sameSide(v, p)) Screen.sound(v, "gold.steal", 0.8f, 1f);
            }
            if (mine) {
                for (int i = 0; i < 6; i++) {
                    final float pitch = 0.9f + i * 0.12f;
                    org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> v.playSound(v.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, pitch), 12L + i * 2);
                }
                Screen.title(v, Component.empty(), Component.text("+" + amount + " GOLD", GOLD, TextDecoration.BOLD), 2, 22, 10);
            }
        }
        return p;
    }

    private boolean sameSide(Player a, Player b) {
        ArenaPlayer x = null, y = null;
        for (ArenaPlayer ap : bout.participants()) {
            if (ap.uuid().equals(a.getUniqueId())) x = ap;
            if (ap.uuid().equals(b.getUniqueId())) y = ap;
        }
        return x != null && y != null && x.side() == y.side();
    }

    private void hideBar() {
        for (UUID id : barViewers) {
            Player p = org.bukkit.Bukkit.getPlayer(id);
            if (p != null) p.hideBossBar(bar);
        }
        barViewers.clear();
    }

    public void remove() {
        gone = true;
        hideBar();
        for (Entity e : entities) if (e != null && e.isValid()) e.remove();
        entities.clear();
    }
}
