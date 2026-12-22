package de.marc.arena.arena;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.event.ArenaEvent;
import org.bukkit.Material;
import org.bukkit.Particle;

import java.util.List;
import java.util.function.Function;

/**
 * Eine Arena-Art für das Spiel: Bauplan + Anzeige-Infos + Ambiente + Ereignisse.
 */
public final class ArenaType implements ArenaInfo {

    /** Umgebungspartikel rund um die Spieler (sparsam). */
    public record Ambient(Particle particle, int count, double spread, double speed) {}

    private final ArenaDesign design;
    private final Material icon;
    private final List<Ambient> ambient;
    private final List<Function<SlotInstance, ArenaEvent>> events;

    ArenaType(ArenaDesign design, List<Ambient> ambient, List<Function<SlotInstance, ArenaEvent>> events) {
        this.design = design;
        Material m = Material.matchMaterial(design.icon());
        this.icon = m != null ? m : Material.GRASS_BLOCK;
        this.ambient = ambient;
        this.events = events;
    }

    public ArenaDesign design() { return design; }
    public List<Ambient> ambient() { return ambient; }
    public List<Function<SlotInstance, ArenaEvent>> events() { return events; }

    @Override public String id() { return design.id(); }
    @Override public String displayName() { return design.displayName(); }
    @Override public String description() { return design.description(); }
    @Override public Material icon() { return icon; }
    @Override public boolean special() { return design.special(); }

    @Override public String toString() { return id(); }
}
