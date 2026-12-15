package de.marc.arena.game.match;

/** Phasen eines Matches. */
public enum Phase {
    PREPARATION("Vorbereitung"),
    WAITING("Arena wird gebaut"),
    ANNOUNCE("Gleich geht's los"),
    COMBAT("Kampf"),
    ROUND_END("Rundenende"),
    ENDED("Matchende"),
    /** Freies Testen außerhalb eines Matches (/arena give ohne Match). */
    SANDBOX("Testmodus");

    private final String displayName;
    Phase(String displayName) { this.displayName = displayName; }
    public String displayName() { return displayName; }
}
