package de.marc.arena.game.mutation;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.GameContext;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.game.match.ArenaPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Verwaltet Mutations-Instanzen der Spieler und ruft die Hooks abgesichert auf:
 * jede Exception wird geloggt, das Match läuft weiter.
 */
public final class MutationHost {

    private final Plugin plugin;
    private final MutationRegistry registry;
    private final GameContext ctx;
    private final Map<String, Integer> errorCounts = new HashMap<>();

    public MutationHost(Plugin plugin, MutationRegistry registry, GameContext ctx) {
        this.plugin = plugin;
        this.registry = registry;
        this.ctx = ctx;
    }

    public MutationRegistry registry() { return registry; }

    /** Erzeugt eine neue Instanz, bindet sie und ruft onAcquire. Gibt null zurück, wenn das fehlschlägt. */
    public Mutation give(ArenaPlayer ap, Player player, String id) {
        Mutation m;
        try {
            m = registry.create(id);
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Mutation " + id + " konnte nicht erzeugt werden", e);
            return null;
        }
        m.bind(ctx, player);
        ap.mutations().add(m);
        run(m, "onAcquire", Mutation::onAcquire);
        return m;
    }

    /** Bindet alle Mutationen neu an ein (nach Rejoin neues) Player-Objekt. */
    public void rebind(ArenaPlayer ap, Player player) {
        for (Mutation m : ap.mutations()) m.bind(ctx, player);
    }

    public void removeAll(ArenaPlayer ap) {
        for (Mutation m : new ArrayList<>(ap.mutations())) {
            run(m, "onRemove", Mutation::onRemove);
            ap.stats().removeSource("mut:" + m.id());
        }
        ap.mutations().clear();
    }

    public void remove(ArenaPlayer ap, Mutation m) {
        run(m, "onRemove", Mutation::onRemove);
        ap.stats().removeSource("mut:" + m.id());
        ap.mutations().remove(m);
    }

    // ---------------- Hook-Aufrufe ----------------

    public void roundStart(ArenaPlayer ap) { each(ap, "onRoundStart", Mutation::onRoundStart); }
    public void roundEnd(ArenaPlayer ap, boolean won) { each(ap, "onRoundEnd", m -> m.onRoundEnd(won)); }
    public void tick(ArenaPlayer ap, int tick) { each(ap, "onTick", m -> m.onTick(tick)); }
    public void attack(ArenaPlayer ap, DamageInfo info) { each(ap, "onAttack", m -> m.onAttack(info)); }
    public void damaged(ArenaPlayer ap, DamageInfo info) { each(ap, "onDamaged", m -> m.onDamaged(info)); }
    public void kill(ArenaPlayer ap, Player victim) { each(ap, "onKill", m -> m.onKill(victim)); }
    public void assist(ArenaPlayer ap, Player victim) { each(ap, "onAssist", m -> m.onAssist(victim)); }
    public void death(ArenaPlayer ap, Player killer) { each(ap, "onDeath", m -> m.onDeath(killer)); }
    public void allyDeath(ArenaPlayer ap, Player ally) { each(ap, "onAllyDeath", m -> m.onAllyDeath(ally)); }
    public void shoot(ArenaPlayer ap, Projectile projectile) { each(ap, "onShoot", m -> m.onShoot(projectile)); }
    public void projectileHit(ArenaPlayer ap, Projectile projectile, Entity hit) { each(ap, "onProjectileHit", m -> m.onProjectileHit(projectile, hit)); }
    public void jump(ArenaPlayer ap) { each(ap, "onJump", Mutation::onJump); }
    public void sneak(ArenaPlayer ap, boolean sneaking) { each(ap, "onSneak", m -> m.onSneak(sneaking)); }

    /** Fragt alle Mutationen, ob der Besitzer einen tödlichen Treffer überlebt. Stoppt beim ersten true. */
    public boolean lethal(ArenaPlayer ap, DamageInfo info) {
        for (Mutation m : new ArrayList<>(ap.mutations())) {
            try {
                if (m.onLethalDamage(info)) return true;
            } catch (Throwable t) {
                log(m, "onLethalDamage", t);
            }
        }
        return false;
    }

    /** onActivate abgesichert. */
    public boolean activate(Mutation m) {
        try {
            return m.onActivate();
        } catch (Throwable t) {
            log(m, "onActivate", t);
            return false;
        }
    }

    private void each(ArenaPlayer ap, String hook, Consumer<Mutation> call) {
        List<Mutation> list = ap.mutations();
        if (list.isEmpty()) return;
        for (Mutation m : new ArrayList<>(list)) run(m, hook, call);
    }

    private void run(Mutation m, String hook, Consumer<Mutation> call) {
        try {
            call.accept(m);
        } catch (Throwable t) {
            log(m, hook, t);
        }
    }

    private void log(Mutation m, String hook, Throwable t) {
        String key = m.id() + "#" + hook;
        int count = errorCounts.merge(key, 1, Integer::sum);
        if (count == 1) {
            plugin.getLogger().log(Level.WARNING, "Fehler in Mutation '" + m.id() + "' bei " + hook, t);
        } else if (count == 10 || count % 200 == 0) {
            plugin.getLogger().warning("Mutation '" + m.id() + "' wirft weiter Fehler bei " + hook + " (" + count + "x): " + t);
        }
    }
}
