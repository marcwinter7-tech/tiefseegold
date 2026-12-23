package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import io.papermc.paper.entity.TeleportFlag;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Mitfahren auf einem Teil der Kulisse: Der Spieler sitzt auf einem unsichtbaren Platz, Schleichen steigt ab. */
final class Ride {
    private final SlotInstance arena;
    private final Map<UUID, Entity> seats = new HashMap<>();
    private final Set<UUID> left = new HashSet<>();

    Ride(SlotInstance arena) { this.arena = arena; }

    boolean has(Player p) { return seats.containsKey(p.getUniqueId()); }

    /** Aufspringen; wer einmal abgestiegen ist, kommt nicht noch einmal drauf. */
    boolean mount(Player p, Location at) {
        if (left.contains(p.getUniqueId()) || has(p) || p.isInsideVehicle()) return false;
        ItemDisplay d = arena.world().spawn(at, ItemDisplay.class, e -> { e.setPersistent(false); e.setTeleportDuration(2); });
        arena.trackEntity(d);
        if (!d.addPassenger(p)) { d.remove(); return false; }
        seats.put(p.getUniqueId(), d);
        p.setFallDistance(0);
        return true;
    }

    /** Platz nachführen; false, wenn der Spieler abgestiegen ist. */
    boolean move(Player p, Location to) {
        Entity d = seats.get(p.getUniqueId());
        if (d == null) return false;
        if (!d.isValid() || !d.getPassengers().contains(p)) { drop(p); return false; }
        to.setYaw(0); to.setPitch(0);
        d.teleport(to, TeleportFlag.EntityState.RETAIN_PASSENGERS);
        p.setFallDistance(0);
        return true;
    }

    /** Absteigen, mit Schwung. */
    void jump(Player p, Vector v) {
        drop(p);
        p.setVelocity(v);
        p.setFallDistance(0);
    }

    private void drop(Player p) {
        Entity d = seats.remove(p.getUniqueId());
        left.add(p.getUniqueId());
        if (d != null) { d.eject(); d.remove(); }
    }

    void clear() {
        for (Entity d : seats.values()) { d.eject(); d.remove(); }
        seats.clear();
    }
}
