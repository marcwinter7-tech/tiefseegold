package de.marc.arena.api;

public enum MutationKind {
    /** Wirkt dauerhaft (Werte, Trigger bei Treffern usw.). */
    PASSIVE,
    /** Wird über ein Fähigkeits-Item (Rechtsklick) ausgelöst und hat eine Abklingzeit. */
    ACTIVE
}
