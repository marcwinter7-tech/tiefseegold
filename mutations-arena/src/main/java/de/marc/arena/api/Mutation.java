package de.marc.arena.api;

import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;

import java.util.Set;

/**
 * Eine Mutation (Karte), die ein Spieler im Draft zieht und bis zum Matchende behält.
 *
 * Lebenszyklus: Die Registry erzeugt pro Spieler eine NEUE Instanz (Zustand darf also in Feldern
 * liegen). Der Spielkern ruft {@link #bind} und dann {@link #onAcquire()} auf. Hooks werden nur
 * aufgerufen, solange der Besitzer lebend kämpft, außer onAcquire/onRemove/onRoundStart/onRoundEnd.
 *
 * Unterklassen übergeben Metadaten im Konstruktor und überschreiben nur die Hooks, die sie brauchen.
 */
public abstract class Mutation {

    private final String id;
    private final String name;
    private final Rarity rarity;
    private final Material icon;
    private final String description;
    private final MutationKind kind;
    private final int cooldownSeconds;
    private final Set<String> tags;

    protected GameContext ctx;
    protected Player owner;

    /**
     * @param id              eindeutig, klein, mit Bindestrichen (z. B. "blut-durst")
     * @param name            deutscher Anzeigename
     * @param description     deutscher Text, kurz und konkret mit Zahlen (MiniMessage erlaubt)
     * @param kind            PASSIVE oder ACTIVE
     * @param cooldownSeconds nur für ACTIVE, sonst 0
     * @param tags            Kategorien wie "kampf", "fernkampf", "bewegung", "verteidigung", "team", "gold", "chaos"
     */
    protected Mutation(String id, String name, Rarity rarity, Material icon, String description,
                       MutationKind kind, int cooldownSeconds, String... tags) {
        this.id = id;
        this.name = name;
        this.rarity = rarity;
        this.icon = icon;
        this.description = description;
        this.kind = kind;
        this.cooldownSeconds = cooldownSeconds;
        this.tags = Set.of(tags);
    }

    public final String id() { return id; }
    public final String name() { return name; }
    public final Rarity rarity() { return rarity; }
    public final Material icon() { return icon; }
    public final String description() { return description; }
    public final MutationKind kind() { return kind; }
    public final int cooldownSeconds() { return cooldownSeconds; }
    public final Set<String> tags() { return tags; }
    public final Player owner() { return owner; }

    /** Vom Spielkern aufgerufen, bevor onAcquire läuft. */
    public final void bind(GameContext ctx, Player owner) {
        this.ctx = ctx;
        this.owner = owner;
    }

    /** Darf nur angeboten werden, wenn es Teamkameraden gibt (true = nicht im FFA). */
    public boolean requiresAlly() { return false; }

    /** Wird diese Mutation in diesem Modus angeboten? */
    public boolean availableIn(ArenaMode mode) { return !((requiresAlly() || tags.contains("team")) && mode == ArenaMode.FFA); }

    /** Stat-Quelle für {@link PlayerStats}; der Spielkern entfernt sie bei onRemove automatisch. */
    protected final String source() { return "mut:" + id; }

    // ---------------- Hooks ----------------

    /** Einmalig beim Ziehen. Typisch: Werte über ctx.stats(owner).add(source(), ...) setzen. */
    public void onAcquire() {}

    /** Beim Entfernen (Matchende oder Tausch). Stat-Quelle source() wird danach automatisch entfernt. */
    public void onRemove() {}

    /** Zu Beginn jeder Kampfrunde, nachdem das Inventar wiederhergestellt wurde. Items hier geben. */
    public void onRoundStart() {}

    /** Am Ende jeder Runde (auch wenn tot). won = eigenes Team/Spieler hat die Runde gewonnen. */
    public void onRoundEnd(boolean won) {}

    /** Alle 5 Ticks (0,25 s) während der Kampfphase, solange der Besitzer lebt. tick zählt ab Rundenstart in Ticks. */
    public void onTick(int tick) {}

    /** Besitzer trifft jemanden (Nahkampf, Projektil oder eigene Beschwörung). Schaden hier verändern. */
    public void onAttack(DamageInfo info) {}

    /** Besitzer wird getroffen (von Spielern, Kreaturen, Fähigkeiten, Feuerring ...). */
    public void onDamaged(DamageInfo info) {}

    /**
     * Treffer wäre tödlich. true zurückgeben = Besitzer überlebt (der Kern setzt ihn dann auf 1 HP,
     * außer die Mutation setzt selbst Leben). Wird vor dem Ausscheiden aufgerufen.
     */
    public boolean onLethalDamage(DamageInfo info) { return false; }

    /** Besitzer hat einen Gegner ausgeschaltet (Kill-Zuschreibung inkl. Fähigkeiten). */
    public void onKill(Player victim) {}

    /** Besitzer hat bei einem Kill assistiert. */
    public void onAssist(Player victim) {}

    /** Besitzer ist in dieser Runde ausgeschieden. */
    public void onDeath(Player killer) {}

    /** Ein Teamkamerad ist ausgeschieden. */
    public void onAllyDeath(Player ally) {}

    /** Besitzer hat ein Projektil abgefeuert (Pfeil, Dreizack, Schneeball, ...). */
    public void onShoot(Projectile projectile) {}

    /** Ein Projektil des Besitzers hat etwas getroffen (hit kann null sein = Block). */
    public void onProjectileHit(Projectile projectile, Entity hit) {}

    /** Besitzer springt (Paper PlayerJumpEvent). */
    public void onJump() {}

    /** Besitzer schleicht (true) oder hört auf (false). */
    public void onSneak(boolean sneaking) {}

    /**
     * Nur ACTIVE: Fähigkeits-Item wurde benutzt (Rechtsklick). Abklingzeit läuft nur an,
     * wenn true zurückgegeben wird (z. B. false, wenn kein Ziel in Reichweite).
     */
    public boolean onActivate() { return false; }
}
