package de.marc.arena.api;

/** Spielmodus eines Matches. */
public enum ArenaMode {
    /** Zwei Teams zu je zwei Spielern. */
    DUO("2 gegen 2"),
    /** Jeder gegen jeden (1v1v1v1), pro Runde wechselnde Duelle. */
    FFA("Jeder gegen jeden");

    private final String displayName;
    ArenaMode(String displayName) { this.displayName = displayName; }
    public String displayName() { return displayName; }
}
