package de.marc.arena.game;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Schalter aus dem Admin-Menü (gelten bis zum Neustart). */
public final class AdminSettings {

    private final Set<UUID> god = new HashSet<>();
    private final Set<UUID> noCooldown = new HashSet<>();
    private boolean ringPaused;
    private String forcedArena;

    public boolean god(UUID id) { return god.contains(id); }
    public boolean toggleGod(UUID id) { if (!god.remove(id)) { god.add(id); return true; } return false; }

    public boolean noCooldown(UUID id) { return noCooldown.contains(id); }
    public boolean toggleNoCooldown(UUID id) { if (!noCooldown.remove(id)) { noCooldown.add(id); return true; } return false; }

    public boolean ringPaused() { return ringPaused; }
    public boolean toggleRingPaused() { ringPaused = !ringPaused; return ringPaused; }

    public String forcedArena() { return forcedArena; }
    public void setForcedArena(String id) { this.forcedArena = id; }
    /** Liefert die festgelegte Arena einmalig und setzt sie zurück. */
    public String consumeForcedArena() { String a = forcedArena; forcedArena = null; return a; }
}
