package de.marc.arena.game.combat;

import de.marc.arena.game.GameManager;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Vergrößerte Spieler (z. B. „Riese“) sind nur für die anderen groß: Sie selbst behalten Augenhöhe, Reichweite und
 * Trefferbox, sonst schauen sie über normale Gegner hinweg und treffen sie nicht. Nahkampf gegen den großen Körper
 * entscheidet der Client des Angreifers, Geschosse werden hier gegen den großen Körper geprüft.
 */
public final class GiantView implements Listener {

    private static final Map<UUID, Double> SIZE = new HashMap<>();
    private static Method getHandle, send, setBase;
    private static java.lang.reflect.Field connection;
    private static Constructor<?> packet, instance;
    private static Object scale;
    private static boolean ready, failed;

    private final GameManager manager;
    private int tick;

    public GiantView(GameManager manager) {
        this.manager = manager;
        Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 20L, 1L);
    }

    /** Läuft die reine Anzeige auf dieser Serverversion? Sonst wird der Spieler wie früher wirklich größer. */
    static boolean available(Player p) {
        if (!ready && !failed) try { init(p); } catch (ReflectiveOperationException | RuntimeException e) { fail(e); }
        return !failed;
    }

    /** @param size zusätzliche Größe (1.0 = doppelt so groß), 0 = normal */
    static void set(Player p, double size) {
        Double old = SIZE.get(p.getUniqueId());
        if ((old == null ? 0 : old) == size) return;
        if (size <= 0) SIZE.remove(p.getUniqueId()); else SIZE.put(p.getUniqueId(), size);
        show(p);
    }

    private static void show(Player p) {
        for (Player v : p.getTrackedBy()) if (v != p) show(v, p);
    }

    private static void show(Player viewer, Player giant) {
        if (failed || !viewer.isOnline()) return;
        try {
            Object inst = instance.newInstance(scale, (Consumer<Object>) x -> {});
            setBase.invoke(inst, 1 + SIZE.getOrDefault(giant.getUniqueId(), 0.0));
            send.invoke(connection.get(getHandle.invoke(viewer)), packet.newInstance(giant.getEntityId(), List.of(inst)));
        } catch (ReflectiveOperationException | RuntimeException e) { fail(e); }
    }

    private static void fail(Exception e) {
        failed = true;
        Bukkit.getLogger().warning("[MutationsArena] Riesen-Anzeige nicht verfügbar, Spieler werden wirklich größer: " + e);
    }

    private static void init(Player p) throws ReflectiveOperationException {
        getHandle = p.getClass().getMethod("getHandle");
        Object handle = getHandle.invoke(p);
        connection = handle.getClass().getField("connection");
        send = connection.get(handle).getClass().getMethod("send", Class.forName("net.minecraft.network.protocol.Packet"));
        scale = Class.forName("net.minecraft.world.entity.ai.attributes.Attributes").getField("SCALE").get(null);
        Class<?> inst = Class.forName("net.minecraft.world.entity.ai.attributes.AttributeInstance");
        instance = inst.getConstructor(Class.forName("net.minecraft.core.Holder"), Consumer.class);
        setBase = inst.getMethod("setBaseValue", double.class);
        packet = Class.forName("net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket").getConstructor(int.class, java.util.Collection.class);
        ready = true;
    }

    /** Wer den Riesen neu sieht, bekommt zuerst die echte Größe – kurz danach die große. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrack(PlayerTrackEntityEvent e) {
        if (!(e.getEntity() instanceof Player g) || !SIZE.containsKey(g.getUniqueId())) return;
        Player v = e.getPlayer();
        Bukkit.getScheduler().runTask(manager.plugin(), () -> { if (g.isOnline() && SIZE.containsKey(g.getUniqueId())) show(v, g); });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { SIZE.remove(e.getPlayer().getUniqueId()); }

    private void tick() {
        tick++;
        if (SIZE.isEmpty()) return;
        for (UUID id : List.copyOf(SIZE.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) { SIZE.remove(id); continue; }
            if (tick % 20 == 0) show(p);
            projectiles(p, 1 + SIZE.get(id));
        }
    }

    private void projectiles(Player p, double s) {
        var match = manager.match();
        if (match == null || !match.isFighting(p)) return;
        Location l = p.getLocation();
        double w = p.getWidth() * s / 2;
        BoundingBox box = new BoundingBox(l.getX() - w, l.getY(), l.getZ() - w, l.getX() + w, l.getY() + p.getHeight() * s, l.getZ() + w);
        for (Entity e : p.getWorld().getNearbyEntities(box.clone().expand(4), x -> x instanceof Projectile)) {
            Projectile pr = (Projectile) e;
            if (pr instanceof EnderPearl || pr instanceof FishHook || pr.getShooter() == p || pr instanceof AbstractArrow a && a.isInBlock()) continue;
            if (pr.getShooter() instanceof Player sh && !match.context().isEnemy(sh, p)) continue;
            Vector v = pr.getVelocity(), from = pr.getLocation().toVector();
            double len = v.length();
            if (len < .05) continue;
            var hit = box.contains(from) ? from : null;
            if (hit == null) { var r = box.rayTrace(from, v, len); if (r == null) continue; hit = r.getHitPosition(); }
            double d = hit.distance(from);
            if (d > .01 && p.getWorld().rayTraceBlocks(pr.getLocation(), v, d) != null) continue;
            // durchschlagende Pfeile treffen denselben Riesen nur einmal
            if (pr.addScoreboardTag("mutarena_riese_" + p.getEntityId())) pr.hitEntity(p);
        }
    }
}
