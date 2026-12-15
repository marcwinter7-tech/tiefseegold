package de.marc.arena.api;

/**
 * Werte, die Mutationen und Shop-Items verändern können. Alle Werte addieren sich.
 * "Anteil" heißt: 0.10 = +10 %. Der Spielkern wertet sie aus (siehe DESIGN.md "Schadens-Pipeline").
 */
public enum StatType {
    /** Zusätzliche maximale Lebenspunkte (2.0 = ein Herz). Attribut. */
    MAX_HEALTH("Max. Leben", false),
    /** Anteil Bonusschaden auf alles. */
    DAMAGE("Schaden", true),
    /** Anteil Bonusschaden nur im Nahkampf. */
    MELEE_DAMAGE("Nahkampfschaden", true),
    /** Anteil Bonusschaden nur mit Projektilen. */
    PROJECTILE_DAMAGE("Fernkampfschaden", true),
    /** Fester Zusatzschaden pro Treffer (Lebenspunkte). */
    FLAT_DAMAGE("Zusatzschaden", false),
    /** Anteil Schadensreduktion (gedeckelt auf 0.75). */
    DAMAGE_REDUCTION("Schadensreduktion", true),
    /** Anteil des verursachten Schadens, der heilt. */
    LIFESTEAL("Lebensraub", true),
    /** Chance auf kritischen Treffer (0..1). */
    CRIT_CHANCE("Krit-Chance", true),
    /** Zusätzlicher Krit-Multiplikator (Basis-Krit = x1.5). */
    CRIT_DAMAGE("Krit-Schaden", true),
    /** Chance, einem Treffer komplett auszuweichen (gedeckelt auf 0.5). */
    DODGE_CHANCE("Ausweichen", true),
    /** Anteil reflektierter Schaden an Nahkampf-Angreifer. */
    THORNS("Dornen", true),
    /** Anteil Bonus auf alle Heilung, die man erhält. */
    HEALING_POWER("Heilkraft", true),
    /** Lebenspunkte pro Sekunde während des Kampfes. */
    REGENERATION("Regeneration", false),
    /** Anteil Bonus-Laufgeschwindigkeit. Attribut. */
    MOVE_SPEED("Tempo", true),
    /** Anteil Bonus-Rückstoß beim Schlagen. Attribut. */
    ATTACK_KNOCKBACK("Rückstoß", true),
    /** Rückstoßresistenz 0..1. Attribut. */
    KNOCKBACK_RESIST("Standfestigkeit", true),
    /** Anteil Bonus-Sprungkraft. Attribut. */
    JUMP_STRENGTH("Sprungkraft", true),
    /** Anteil Größenänderung (-0.5 = halb so groß). Attribut. */
    SIZE("Größe", true),
    /** Anteil Abklingzeitverkürzung für aktive Mutationen (gedeckelt auf 0.6). */
    COOLDOWN_REDUCTION("Abklingzeit-Verkürzung", true),
    /** Anteil Bonusgold auf alle Goldeinnahmen. */
    GOLD_BONUS("Goldbonus", true);

    private final String displayName;
    private final boolean percent;

    StatType(String displayName, boolean percent) {
        this.displayName = displayName;
        this.percent = percent;
    }

    public String displayName() { return displayName; }
    /** true, wenn der Wert als Prozent angezeigt wird. */
    public boolean percent() { return percent; }
}
