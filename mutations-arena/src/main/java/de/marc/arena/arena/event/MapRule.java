package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;

/** Dauerregel einer Special-Arena, die während der ganzen Runde läuft (z. B. Randstücke, die versinken). */
public interface MapRule {
    /** @param age Ticks seit Rundenbeginn */
    void tick(int age);

    /** null, wenn die Arena keine eigene Regel hat. */
    static MapRule of(SlotInstance a) {
        return switch (a.type().id()) {
            case "krakensturm" -> new KrakenRule(a);
            case "neonfall" -> new NeonRule(a);
            case "albtraum-jahrmarkt" -> new FairRule(a);
            case "kippstadt" -> new TiltRule(a);
            default -> null;
        };
    }
}
