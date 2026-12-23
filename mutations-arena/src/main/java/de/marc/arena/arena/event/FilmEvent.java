package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import de.marc.arena.arena.spezial.SpecialScene;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ereignis einer Special-Arena, deren Kulisse als Film läuft: Bild (Abschnitt im Film), Ton
 * (spezial.&lt;arena&gt;.&lt;ereignis&gt;) und Lichtblitze starten gemeinsam bei t = 0, die Unterklasse macht nur die Wirkung.
 */
public abstract class FilmEvent extends ArenaEvent {
    protected final String id;
    protected final SpecialScene scene;
    protected final int length;
    protected final Set<UUID> hit = new HashSet<>();
    private final Set<Block> solid = new HashSet<>();
    private final double[][] flashes;

    /** @param warn Sekunden bis zur Wirkung, @param seconds Länge des Films */
    protected FilmEvent(SlotInstance arena, String id, double warn, double seconds) {
        super(arena);
        this.id = id;
        scene = arena.scene();
        length = (int) Math.round(seconds * 20);
        flashes = scene == null ? new double[0][] : scene.flashes(id);
        present(id, (int) Math.round(warn * 20), length - (int) Math.round(warn * 20));
    }

    @Override
    protected final boolean step(int t) {
        if (t == 0 && scene != null) {
            scene.play(part());
            String s = "mutationsarena:spezial." + arena.type().id().replace('-', '_') + "." + id;
            for (Player p : arena.viewers()) if (packActive.test(p)) p.playSound(p.getLocation(), s, SoundCategory.AMBIENT, 1f, 1f);
        }
        for (double[] f : flashes) if (t == (int) Math.round(f[0] * 20))
            for (Player p : arena.viewers()) host.flash(p, (int) (f[2] * 255) << 16 | (int) (f[3] * 255) << 8 | (int) (f[4] * 255), f[1]);
        if (t >= length) { restore(); return false; }
        effect(t / 20.0, t);
        return true;
    }

    /** Abschnitt im Film; Ereignisse mit mehreren Spielarten wählen hier. */
    protected String part() { return id; }

    /** Wirkung im Spiel. @param k Sekunden seit Filmbeginn (gleiche Uhr wie im Entwurf), @param t Ticks */
    protected abstract void effect(double k, int t);

    /** Genau in diesem Tick ist die Sekunde s erreicht. */
    protected static boolean now(int t, double s) { return t == (int) Math.round(s * 20); }

    /** Ort relativ zur Arenamitte (Entwurfs-Koordinaten). */
    protected Vector rel(Player p) { Location l = p.getLocation(), o = arena.rel(0, 0, 0); return new Vector(l.getX() - o.getX(), l.getY() - o.getY(), l.getZ() - o.getZ()); }

    /** Unsichtbar begehbar, solange das Ereignis läuft (die Kulisse zeigt, was dort ist). */
    protected void solid(int x, int y, int z) {
        Block b = arena.relBlock(x, y, z);
        if (!b.getType().isAir() || arena.isTemp(b)) return;
        for (Player p : arena.fighters()) if (p.getBoundingBox().overlaps(org.bukkit.util.BoundingBox.of(b))) return;
        arena.setTemp(b, Material.BARRIER.createBlockData());
        solid.add(b);
    }

    protected void clearSolid() { for (Block b : solid) arena.restoreTemp(b); solid.clear(); }

    protected void sound(Location at, Sound s, float vol, float pitch) { for (Player p : arena.viewers()) p.playSound(at == null ? p.getLocation() : at, s, vol, pitch); }

    protected static boolean grounded(Player p) { return ((Entity) p).isOnGround(); }

    /** Fester Block über dem Kopf (höchstens h Blöcke darüber)? */
    protected boolean roof(Player p, int h) {
        Block b = p.getEyeLocation().getBlock();
        for (int i = 1; i <= h; i++) if (b.getRelative(0, i, 0).getType().isSolid()) return true;
        return false;
    }

    protected List<Player> fighters() { return arena.fighters(); }

    @Override
    public void restore() { clearSolid(); if (scene != null) scene.calm(); }
}
