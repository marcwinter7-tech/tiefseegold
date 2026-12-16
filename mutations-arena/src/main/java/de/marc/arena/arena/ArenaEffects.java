package de.marc.arena.arena;

import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.event.ArenaEvent;
import de.marc.arena.arena.event.BlizzardEvent;
import de.marc.arena.arena.event.BloodMoonEvent;
import de.marc.arena.arena.event.BountyEvent;
import de.marc.arena.arena.event.GoldRainEvent;
import de.marc.arena.arena.event.MaelstromEvent;
import de.marc.arena.arena.event.MeteorEvent;
import de.marc.arena.arena.event.MushroomPadEvent;
import de.marc.arena.arena.event.NightEvent;
import de.marc.arena.arena.event.ZeroGravityEvent;
import de.marc.arena.arena.event.CrumbleEvent;
import de.marc.arena.arena.event.FallingSpikesEvent;
import de.marc.arena.arena.event.GeyserEvent;
import de.marc.arena.arena.event.GustEvent;
import de.marc.arena.arena.event.LightningEvent;
import de.marc.arena.arena.event.ResonanceEvent;
import de.marc.arena.arena.event.SporeEvent;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Dolphin;
import org.bukkit.entity.Entity;
import org.bukkit.entity.GlowSquid;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Squid;
import org.bukkit.entity.TropicalFish;
import org.bukkit.entity.Turtle;

import java.util.List;
import java.util.function.Function;

/** Pro Arena: Ambiente-Partikel, Ereignisse und Sonder-Effekte beim Rundenstart. */
final class ArenaEffects {
    private ArenaEffects() {}

    /** Ereignis nach Id (für /arena event und die Arena-Launen). "kopfgeld:<uuid>" markiert einen Spieler. */
    static ArenaEvent create(String id, SlotInstance s) {
        if (id.startsWith("kopfgeld:")) {
            try { return new BountyEvent(s, java.util.UUID.fromString(id.substring(9))); } catch (IllegalArgumentException e) { return null; }
        }
        return switch (id) {
            case "blitz" -> new LightningEvent(s);
            case "sturm" -> new GustEvent(s);
            case "vulkan" -> new GeyserEvent(s, true);
            case "fontaene" -> new GeyserEvent(s, false);
            case "nacht" -> new NightEvent(s);
            case "blizzard" -> new BlizzardEvent(s);
            case "mahlstrom" -> new MaelstromEvent(s);
            case "pilze" -> new MushroomPadEvent(s);
            case "resonanz" -> new ResonanceEvent(s);
            case "sporen" -> new SporeEvent(s);
            case "tropfstein" -> new FallingSpikesEvent(s, false);
            case "bruecke" -> new CrumbleEvent(s, "bridge", 6, false);
            case "hecken" -> new CrumbleEvent(s, "gate", 4, true);
            case "goldregen" -> new GoldRainEvent(s);
            case "blutmond" -> new BloodMoonEvent(s);
            case "meteor" -> new MeteorEvent(s);
            case "schwerelos" -> new ZeroGravityEvent(s);
            default -> null;
        };
    }

    static boolean knows(String id) {
        return id != null && (id.startsWith("kopfgeld:") || ArenaEvent.META.containsKey(id));
    }

    static ArenaType typeFor(ArenaDesign d) {
        List<ArenaType.Ambient> amb;
        List<Function<SlotInstance, ArenaEvent>> ev;
        switch (d.id()) {
            case "saeulenhalle" -> {
                amb = List.of(new ArenaType.Ambient(Particle.WHITE_ASH, 3, 12, 0));
                ev = List.of(LightningEvent::new);
            }
            case "schwebende_inseln" -> {
                amb = List.of(new ArenaType.Ambient(Particle.CLOUD, 1, 14, 0.01), new ArenaType.Ambient(Particle.END_ROD, 1, 12, 0.01));
                ev = List.of(GustEvent::new, s -> new CrumbleEvent(s, "bridge", 6, false));
            }
            case "lavagrube" -> {
                amb = List.of(new ArenaType.Ambient(Particle.ASH, 6, 12, 0), new ArenaType.Ambient(Particle.LAVA, 1, 10, 0));
                ev = List.of(s -> new GeyserEvent(s, true));
            }
            case "labyrinth" -> {
                amb = List.of(new ArenaType.Ambient(Particle.FIREFLY, 3, 10, 0));
                ev = List.of(s -> new CrumbleEvent(s, "gate", 4, true), NightEvent::new);
            }
            case "eisfeld" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SNOWFLAKE, 4, 12, 0.02));
                ev = List.of(BlizzardEvent::new);
            }
            case "unterwasser_dom" -> {
                amb = List.of(new ArenaType.Ambient(Particle.UNDERWATER, 6, 10, 0), new ArenaType.Ambient(Particle.GLOW, 1, 10, 0));
                ev = List.of(MaelstromEvent::new, s -> new GeyserEvent(s, false));
            }
            case "pilzwald" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SPORE_BLOSSOM_AIR, 3, 12, 0), new ArenaType.Ambient(Particle.MYCELIUM, 4, 10, 0));
                ev = List.of(MushroomPadEvent::new, SporeEvent::new);
            }
            case "amethyst_hoehle" -> {
                amb = List.of(new ArenaType.Ambient(Particle.GLOW, 1, 12, 0), new ArenaType.Ambient(Particle.WAX_OFF, 1, 10, 0));
                ev = List.of(s -> new FallingSpikesEvent(s, false), ResonanceEvent::new);
            }
            case "netherfestung" -> {
                amb = List.of(new ArenaType.Ambient(Particle.CRIMSON_SPORE, 5, 14, 0), new ArenaType.Ambient(Particle.LAVA, 1, 12, 0));
                ev = List.of(s -> new GeyserEvent(s, true), s -> new CrumbleEvent(s, "bridge", 4, false));
            }
            case "kirschgarten" -> {
                amb = List.of(new ArenaType.Ambient(Particle.CHERRY_LEAVES, 5, 14, 0));
                ev = List.of(GustEvent::new, s -> new CrumbleEvent(s, "bridge", 4, false));
            }
            case "tiefe_stadt" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SCULK_SOUL, 1, 14, 0.01), new ArenaType.Ambient(Particle.ASH, 4, 12, 0));
                ev = List.of(NightEvent::new, s -> new FallingSpikesEvent(s, false));
            }
            default -> {
                amb = List.of();
                ev = List.of();
            }
        }
        return new ArenaType(d, amb, ev);
    }

    /** Sonder-Effekte beim Rundenstart (z. B. Fische vor dem Dom). */
    static void onRoundStart(SlotInstance s) {
        if (s.type().id().equals("unterwasser_dom")) {
            List<int[]> water = s.built().marker("sea");
            if (water.isEmpty()) return;
            for (int i = 0; i < 26; i++) {
                int[] m = water.get(s.random.nextInt(water.size()));
                Location l = s.rel(m[0] + 0.5, m[1] + 0.5, m[2] + 0.5);
                Class<? extends LivingEntity> cls = i < 18 ? TropicalFish.class : i < 21 ? Squid.class : i < 23 ? GlowSquid.class
                        : i < 25 ? Turtle.class : Dolphin.class;
                Entity e = s.world().spawn(l, cls, en -> {
                    en.setPersistent(false);
                    en.setInvulnerable(true);
                    en.setCollidable(false);
                    en.setSilent(true);
                    en.setRemoveWhenFarAway(false);
                });
                s.trackEntity(e);
            }
        }
    }

    static void onTick(SlotInstance s) {
        // Platz für arena-spezifische Dauereffekte (derzeit über Ambiente-Partikel abgedeckt).
    }
}
