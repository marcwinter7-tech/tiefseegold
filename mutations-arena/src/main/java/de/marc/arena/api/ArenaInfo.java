package de.marc.arena.api;

import org.bukkit.Material;

/** Metadaten einer Arena für Anzeige (Ankündigung, Menüs). */
public interface ArenaInfo {
    /** z. B. "saeulenhalle" */
    String id();
    /** z. B. "Säulenhalle" */
    String displayName();
    /** Ein Satz, was diese Arena besonders macht. */
    String description();
    Material icon();
    /** Seltene Special-Arena mit eigenem Intro. */
    default boolean special() { return false; }
}
