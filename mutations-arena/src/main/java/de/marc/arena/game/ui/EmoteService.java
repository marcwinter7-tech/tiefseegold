package de.marc.arena.game.ui;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Emotes: kurze, witzige Animationen der echten Spielfigur (Posen, Armschwünge, Sprünge) mit Text-Anzeigen,
 * Partikeln und Sounds. Öffnen mit F (Hand tauschen) außerhalb des Kampfes oder /emote.
 */
public final class EmoteService implements Listener {

    public enum Emote {
        SIX_SEVEN("67", "6-7", Material.CLOCK, 72, "Die Arme gehen abwechselnd hoch und runter – 6… 7… 6… 7…"),
        TWERK("twerk", "Twerk", Material.NOTE_BLOCK, 64, "Blitzschnelles Ducken zum Bassbeat."),
        FISH("fisch", "Toter Fisch", Material.COD, 70, "Flach auf dem Boden zappeln wie ein Fisch an Land."),
        LAUGH("lachen", "Auslachen", Material.SLIME_BALL, 60, "Auf den Nächsten zeigen und sich kaputtlachen."),
        CHICKEN("huhn", "Hühnertanz", Material.EGG, 72, "Mit Flügel-Armen hüpfen – und am Ende ein Ei legen.");

        public final String id, display, hint;
        public final Material icon;
        public final int ticks;

        Emote(String id, String display, Material icon, int ticks, String hint) {
            this.id = id; this.display = display; this.icon = icon; this.ticks = ticks; this.hint = hint;
        }

        public static Emote byId(String s) {
            for (Emote e : values()) if (e.id.equalsIgnoreCase(s) || e.display.equalsIgnoreCase(s) || e.name().equalsIgnoreCase(s)) return e;
            return null;
        }
    }

    private static final String TAG = "mutationsarena_emote";
    private static final long COOLDOWN_MS = 2000;

    private final class Running {
        final Player p;
        final Emote e;
        final Location origin;
        final List<Entity> spawned = new ArrayList<>();
        int t;
        Running(Player p, Emote e) { this.p = p; this.e = e; this.origin = p.getLocation(); }
    }

    private final GameManager manager;
    private final Map<UUID, Running> running = new HashMap<>();
    private final Map<UUID, Long> cooldown = new HashMap<>();
    private BukkitTask task;

    public EmoteService(GameManager manager) {
        this.manager = manager;
    }

    public void start() {
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 1L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Running r : new ArrayList<>(running.values())) end(r, false);
        running.clear();
    }

    // ------------------------------------------------------------------ Auslösen

    /** Darf der Spieler gerade ein Emote zeigen? (nicht im Kampf, in der Arena-Welt) */
    public boolean allowed(Player p) {
        if (!manager.inArenaWorld(p)) return false;
        Match m = manager.match();
        return m == null || !m.isFighting(p);
    }

    public void play(Player p, Emote e) {
        if (!allowed(p)) { p.sendActionBar(Text.mm("<red>Emotes gehen nicht im Kampf.")); return; }
        Running old = running.get(p.getUniqueId());
        if (old != null) end(old, false);
        long now = System.currentTimeMillis();
        Long until = cooldown.get(p.getUniqueId());
        if (until != null && until > now) {
            p.sendActionBar(Text.mm("<gray>Nächstes Emote in <white>" + (int) Math.ceil((until - now) / 1000.0) + " s"));
            return;
        }
        running.put(p.getUniqueId(), new Running(p, e));
        p.sendActionBar(Text.mm("<gold>" + e.display + " <dark_gray>· <gray>F5 zum Zuschauen, Bewegen bricht ab"));
    }

    public void openMenu(Player p) {
        new EmoteMenu(p).open();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (!allowed(p)) return;
        e.setCancelled(true);
        openMenu(p);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p) {
            Running r = running.get(p.getUniqueId());
            if (r != null) end(r, true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Running r = running.get(e.getPlayer().getUniqueId());
        if (r != null) end(r, false);
    }

    // ------------------------------------------------------------------ Ablauf

    private void tick() {
        Iterator<Running> it = running.values().iterator();
        List<Running> done = new ArrayList<>();
        while (it.hasNext()) {
            Running r = it.next();
            if (!r.p.isOnline() || !allowed(r.p)) { done.add(r); continue; }
            Location l = r.p.getLocation();
            double dx = l.getX() - r.origin.getX(), dz = l.getZ() - r.origin.getZ();
            if (!r.p.getWorld().equals(r.origin.getWorld()) || dx * dx + dz * dz > 0.45 * 0.45) { done.add(r); continue; }
            try { step(r); } catch (Throwable t) { done.add(r); continue; }
            if (++r.t >= r.e.ticks) done.add(r);
        }
        for (Running r : done) end(r, true);
    }

    private void end(Running r, boolean cool) {
        running.remove(r.p.getUniqueId());
        for (Entity en : r.spawned) if (en.isValid()) en.remove();
        if (r.p.isOnline()) {
            r.p.setPose(Pose.STANDING, false);
            if (r.e == Emote.CHICKEN && r.t >= r.e.ticks) layEgg(r.p);
            if (r.e == Emote.TWERK && r.t >= r.e.ticks) {
                r.p.getWorld().playSound(r.p.getLocation(), Sound.ENTITY_VILLAGER_CELEBRATE, 1f, 1.2f);
                r.p.getWorld().playSound(r.p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1.2f);
            }
        }
        if (cool) cooldown.put(r.p.getUniqueId(), System.currentTimeMillis() + COOLDOWN_MS);
    }

    private void step(Running r) {
        Player p = r.p;
        Location l = p.getLocation();
        int t = r.t;
        switch (r.e) {
            case SIX_SEVEN -> sixSeven(r, l, t);
            case TWERK -> {
                p.setPose(t % 4 < 2 ? Pose.SNEAKING : Pose.STANDING, true);
                if (t % 4 == 0) {
                    l.getWorld().playSound(l, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.9f, 0.7f);
                    l.getWorld().playSound(l, Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, t % 8 == 0 ? 0.6f : 0.75f);
                }
                if (t % 3 == 0) {
                    Vector back = l.getDirection().setY(0).normalize().multiply(-0.5);
                    l.getWorld().spawnParticle(Particle.NOTE, l.clone().add(back).add(0, 0.9, 0), 1, 0.2, 0.15, 0.2, 1);
                }
            }
            case FISH -> {
                p.setPose(Pose.SWIMMING, true);
                if (t % 10 == 0 && p.isOnGround()) p.setVelocity(new Vector(0, 0.28, 0));
                if (t % 10 == 0) {
                    l.getWorld().playSound(l, Sound.ENTITY_COD_FLOP, 1f, 0.9f + (t % 20) / 40f);
                    l.getWorld().spawnParticle(Particle.SPLASH, l.clone().add(0, 0.3, 0), 12, 0.4, 0.1, 0.4, 0.1);
                }
                if (t == 0) r.spawned.add(label(l.clone().add(0, 1.2, 0), "<aqua><italic>*flop*", 1.0f));
            }
            case LAUGH -> {
                if (t % 4 == 0) p.swingMainHand();
                p.setPose(t % 6 < 3 ? Pose.SNEAKING : Pose.STANDING, true);
                if (t % 15 == 0) {
                    l.getWorld().playSound(l, Sound.ENTITY_WITCH_CELEBRATE, 1f, 1.2f + (t % 30) / 100f);
                    TextDisplay ha = label(l.clone().add(0, 2.3, 0), "<yellow><bold>HAHA", 1.3f);
                    rise(ha);
                    r.spawned.add(ha);
                }
                if (t % 5 == 0) l.getWorld().spawnParticle(Particle.FALLING_WATER, l.clone().add(0, 1.6, 0), 2, 0.2, 0.05, 0.2, 0);
            }
            case CHICKEN -> {
                if (t % 12 == 0 && p.isOnGround()) p.setVelocity(new Vector(0, 0.36, 0));
                if (t % 3 == 0) { if (t % 6 == 0) p.swingMainHand(); else p.swingOffHand(); }
                if (t % 12 == 4) l.getWorld().playSound(l, Sound.ENTITY_CHICKEN_AMBIENT, 1f, 0.9f + (t % 24) / 60f);
                if (t % 4 == 0) l.getWorld().spawnParticle(Particle.ITEM, l.clone().add(0, 1.0, 0), 3, 0.3, 0.3, 0.3, 0.05, new ItemStack(Material.FEATHER));
                if (t == 6) {
                    TextDisplay g = label(l.clone().add(0.6, 2.2, 0), "<white><bold>gack!", 1.1f);
                    rise(g);
                    r.spawned.add(g);
                }
            }
        }
    }

    /** 6-7: Arme abwechselnd, über der rechten Hand eine 6, über der linken eine 7 – jeweils im Takt groß. */
    private void sixSeven(Running r, Location l, int t) {
        Player p = r.p;
        double yaw = Math.toRadians(l.getYaw());
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        if (t == 0) {
            r.spawned.add(label(l.clone().add(right.clone().multiply(0.75)).add(0, 2.1, 0), "<gradient:#FFE14D:#FF9E2C><bold>6", 2.6f));
            r.spawned.add(label(l.clone().add(right.clone().multiply(-0.75)).add(0, 2.1, 0), "<gradient:#7CF3FF:#4D7BFF><bold>7", 2.6f));
        }
        int beat = 7;
        if (t % beat == 0) {
            boolean six = (t / beat) % 2 == 0;
            if (six) p.swingMainHand(); else p.swingOffHand();
            p.setPose(Pose.SNEAKING, true);
            l.getWorld().playSound(l, Sound.BLOCK_NOTE_BLOCK_BASS, 1f, six ? 0.84f : 0.94f);
            l.getWorld().playSound(l, Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 1.2f);
            if (r.spawned.size() >= 2) {
                pop((TextDisplay) r.spawned.get(six ? 0 : 1), 3.8f, 2.6f);
                Location at = r.spawned.get(six ? 0 : 1).getLocation();
                l.getWorld().spawnParticle(Particle.WAX_ON, at, 6, 0.25, 0.25, 0.25, 0.5);
            }
        } else if (t % beat == 3) {
            p.setPose(Pose.STANDING, true);
        }
    }

    private TextDisplay label(Location at, String mini, float scale) {
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.text(Text.mm(mini));
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(org.bukkit.Color.fromARGB(0, 0, 0, 0));
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        });
    }

    private void pop(TextDisplay d, float big, float normal) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(0);
        d.setTransformation(new Transformation(new Vector3f(0, 0.15f, 0), new AxisAngle4f(), new Vector3f(big, big, big), new AxisAngle4f()));
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(5);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(normal, normal, normal), new AxisAngle4f()));
        }, 2L);
    }

    private void rise(TextDisplay d) {
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(14);
            Vector3f s = d.getTransformation().getScale();
            d.setTransformation(new Transformation(new Vector3f(0, 0.9f, 0), new AxisAngle4f(), s, new AxisAngle4f()));
        }, 1L);
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> { if (d.isValid()) d.remove(); }, 16L);
    }

    private void layEgg(Player p) {
        Location l = p.getLocation();
        Item egg = l.getWorld().dropItem(l.clone().add(0, 0.3, 0), new ItemStack(Material.EGG), i -> {
            i.setPickupDelay(Integer.MAX_VALUE);
            i.setVelocity(new Vector(0, 0.15, 0));
            i.setPersistent(false);
            i.addScoreboardTag(TAG);
        });
        l.getWorld().playSound(l, Sound.ENTITY_CHICKEN_EGG, 1f, 1f);
        Bukkit.getScheduler().runTaskLater(manager.plugin(), () -> { if (egg.isValid()) egg.remove(); }, 60L);
    }

    // ------------------------------------------------------------------ Menü

    private final class EmoteMenu extends Menu {
        private static final int[] SLOTS = {11, 12, 13, 14, 15};

        EmoteMenu(Player viewer) {
            super(viewer, 3, Text.mm("<dark_gray>Emotes"));
        }

        @Override
        public void render() {
            inventory.clear();
            for (int s = 0; s < 27; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
            Emote[] all = Emote.values();
            for (int i = 0; i < all.length; i++) {
                Emote e = all[i];
                inventory.setItem(SLOTS[i], Items.of(e.icon).name("<gold><bold>" + e.display)
                        .lore("<gray>" + e.hint).blank().lore("<yellow>Klick zum Abspielen").lore("<dark_gray>/emote " + e.id).hideAll().build());
            }
        }

        @Override
        public void click(int slot, ClickType type) {
            Emote[] all = Emote.values();
            for (int i = 0; i < all.length; i++) {
                if (SLOTS[i] == slot) {
                    viewer.closeInventory();
                    play(viewer, all[i]);
                    return;
                }
            }
        }
    }
}
