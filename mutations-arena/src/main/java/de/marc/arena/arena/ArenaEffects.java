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
            case "klinge", "hack", "jagd" -> de.marc.arena.arena.event.NeonEvent.of(s, id);
            case "griff", "monsterwelle" -> de.marc.arena.arena.event.KrakenEvent.of(s, id);
            case "jahreszeiten", "wurzeln" -> de.marc.arena.arena.event.TreeEvent.of(s, id);
            case "sturzflug", "wiedergeburt" -> de.marc.arena.arena.event.PhoenixEvent.of(s, id);
            case "kippen", "strassenbahn" -> de.marc.arena.arena.event.TiltEvent.of(s, id);
            case "glueckrad", "geisterbahn" -> de.marc.arena.arena.event.FairEvent.of(s, id);
            case "sog", "blasloch", "tunnel", "glockenschlag", "zorn" -> new de.marc.arena.arena.event.SpecialEvent(s, id);
            case "sandsturm", "fluch", "kanonen", "flut", "goldader", "grubengas", "giesskanne", "rasenmaeher", "pollen", "ueberlastung", "kolben", "dampf", "regenbogen", "sternschnuppen", "baerenfalle", "giftgas" -> new de.marc.arena.arena.event.HazardEvent(s, id);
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
            case "endinsel" -> {
                amb = List.of(new ArenaType.Ambient(Particle.PORTAL, 6, 14, 0.2), new ArenaType.Ambient(Particle.REVERSE_PORTAL, 2, 12, 0.01));
                ev = List.of(ZeroGravityEvent::new, MeteorEvent::new);
            }
            case "friedhof" -> {
                amb = List.of(new ArenaType.Ambient(Particle.ASH, 6, 14, 0), new ArenaType.Ambient(Particle.SOUL, 1, 12, 0.01));
                ev = List.of(NightEvent::new, BloodMoonEvent::new);
            }
            case "elderwald" -> {
                amb = List.of(new ArenaType.Ambient(Particle.FIREFLY, 5, 14, 0), new ArenaType.Ambient(Particle.SPORE_BLOSSOM_AIR, 3, 12, 0));
                ev = List.of(NightEvent::new, SporeEvent::new);
            }
            case "pharaonengrab" -> {
                amb = List.of(new ArenaType.Ambient(Particle.WHITE_ASH, 4, 14, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "sandsturm"), s -> new de.marc.arena.arena.event.HazardEvent(s, "fluch"));
            }
            case "piratenbucht" -> {
                amb = List.of(new ArenaType.Ambient(Particle.BUBBLE_POP, 2, 12, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "kanonen"), s -> new de.marc.arena.arena.event.HazardEvent(s, "flut"), s -> new CrumbleEvent(s, "bridge", 4, false));
            }
            case "zwergenmine" -> {
                amb = List.of(new ArenaType.Ambient(Particle.ASH, 5, 14, 0), new ArenaType.Ambient(Particle.WAX_ON, 1, 12, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "goldader"), s -> new de.marc.arena.arena.event.HazardEvent(s, "grubengas"), s -> new FallingSpikesEvent(s, false));
            }
            case "riesengarten" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SPORE_BLOSSOM_AIR, 4, 14, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "giesskanne"), s -> new de.marc.arena.arena.event.HazardEvent(s, "rasenmaeher"), s -> new de.marc.arena.arena.event.HazardEvent(s, "pollen"));
            }
            case "uhrwerk" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SMOKE, 3, 14, 0.01), new ArenaType.Ambient(Particle.ELECTRIC_SPARK, 1, 12, 0.05));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "ueberlastung"), s -> new de.marc.arena.arena.event.HazardEvent(s, "kolben"), s -> new de.marc.arena.arena.event.HazardEvent(s, "dampf"));
            }
            case "einhornwiese" -> {
                amb = List.of(new ArenaType.Ambient(Particle.CHERRY_LEAVES, 4, 14, 0), new ArenaType.Ambient(Particle.END_ROD, 1, 12, 0.01));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "regenbogen"), s -> new de.marc.arena.arena.event.HazardEvent(s, "sternschnuppen"));
            }
            case "fallenkeller" -> {
                amb = List.of(new ArenaType.Ambient(Particle.ASH, 6, 14, 0), new ArenaType.Ambient(Particle.DRIPPING_WATER, 2, 12, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.HazardEvent(s, "baerenfalle"), s -> new de.marc.arena.arena.event.HazardEvent(s, "giftgas"));
            }
            case "tiefe_stadt" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SCULK_SOUL, 1, 14, 0.01), new ArenaType.Ambient(Particle.ASH, 4, 12, 0));
                ev = List.of(NightEvent::new, s -> new FallingSpikesEvent(s, false));
            }
            case "ereignishorizont" -> {
                amb = List.of(new ArenaType.Ambient(Particle.WAX_ON, 2, 16, 0), new ArenaType.Ambient(Particle.WHITE_ASH, 3, 16, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.SpecialEvent(s, "sog"));
            }
            case "himmelswal" -> {
                amb = List.of(new ArenaType.Ambient(Particle.CHERRY_LEAVES, 4, 16, 0), new ArenaType.Ambient(Particle.CLOUD, 1, 18, 0.01));
                ev = List.of(s -> new de.marc.arena.arena.event.SpecialEvent(s, "blasloch"));
            }
            case "mitternachtsexpress" -> {
                amb = List.of();
                ev = List.of(s -> new de.marc.arena.arena.event.SpecialEvent(s, "tunnel"));
            }
            case "blutmond-kathedrale" -> {
                amb = List.of(new ArenaType.Ambient(Particle.CRIMSON_SPORE, 5, 16, 0), new ArenaType.Ambient(Particle.ASH, 5, 16, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.SpecialEvent(s, "glockenschlag"));
            }
            case "haende-des-titanen" -> {
                amb = List.of(new ArenaType.Ambient(Particle.FIREFLY, 4, 16, 0), new ArenaType.Ambient(Particle.SPORE_BLOSSOM_AIR, 3, 16, 0));
                ev = List.of(s -> new de.marc.arena.arena.event.SpecialEvent(s, "zorn"));
            }
            case "neonfall" -> {
                amb = List.of(new ArenaType.Ambient(Particle.ELECTRIC_SPARK, 2, 22, 0));
                ev = List.of(s -> de.marc.arena.arena.event.NeonEvent.of(s, "klinge"), s -> de.marc.arena.arena.event.NeonEvent.of(s, "hack"), s -> de.marc.arena.arena.event.NeonEvent.of(s, "jagd"));
            }
            case "krakensturm" -> {
                amb = List.of(new ArenaType.Ambient(Particle.SPLASH, 6, 18, 0));
                ev = List.of(s -> de.marc.arena.arena.event.KrakenEvent.of(s, "griff"), s -> de.marc.arena.arena.event.KrakenEvent.of(s, "monsterwelle"));
            }
            case "weltenbaum" -> {
                amb = List.of(new ArenaType.Ambient(Particle.FIREFLY, 2, 14, 0));
                ev = List.of(s -> de.marc.arena.arena.event.TreeEvent.of(s, "jahreszeiten"), s -> de.marc.arena.arena.event.TreeEvent.of(s, "wurzeln"));
            }
            case "phoenixhorst" -> {
                amb = List.of(new ArenaType.Ambient(Particle.WHITE_ASH, 3, 16, 0));
                // die Wiedergeburt löst PhoenixRule beim ersten Gefallenen aus
                ev = List.of(s -> de.marc.arena.arena.event.PhoenixEvent.of(s, "sturzflug"));
            }
            case "kippstadt" -> {
                amb = List.of(new ArenaType.Ambient(Particle.WHITE_ASH, 6, 18, 0));
                ev = List.of(s -> de.marc.arena.arena.event.TiltEvent.of(s, "kippen"), s -> de.marc.arena.arena.event.TiltEvent.of(s, "strassenbahn"));
            }
            case "albtraum-jahrmarkt" -> {
                amb = List.of(new ArenaType.Ambient(Particle.FIREFLY, 3, 16, 0));
                ev = List.of(s -> de.marc.arena.arena.event.FairEvent.of(s, "glueckrad"), s -> de.marc.arena.arena.event.FairEvent.of(s, "geisterbahn"));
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
        if (s.type().id().equals("friedhof")) { zombies(s); return; }
        if (s.type().id().equals("einhornwiese")) { unicorns(s); return; }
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

    /** Zombie-Figuren auf dem Friedhof: Rüstungsständer ohne Trefferbox mit Zombiekopf und Lederkleidung. */
    private static void zombies(SlotInstance s) {
        for (int[] m : s.built().marker("zombie")) {
            Location l = s.rel(m[0] + 0.5, m[1], m[2] + 0.5);
            float yaw = (float) Math.toDegrees(Math.atan2(-(m[0]), m[2])) + 180f + (s.random.nextFloat() - 0.5f) * 60f;
            l.setYaw(yaw);
            org.bukkit.entity.ArmorStand a = s.world().spawn(l, org.bukkit.entity.ArmorStand.class, st -> {
                st.setPersistent(false);
                st.setInvulnerable(true);
                st.setMarker(true);
                st.setGravity(false);
                st.setArms(true);
                st.setBasePlate(false);
                st.setSilent(true);
                double tilt = (s.random.nextDouble() - 0.5) * 0.3;
                st.setHeadPose(new org.bukkit.util.EulerAngle(0.15 + tilt, tilt, 0.12));
                st.setRightArmPose(new org.bukkit.util.EulerAngle(-Math.PI / 2 + 0.1, -0.05, 0));
                st.setLeftArmPose(new org.bukkit.util.EulerAngle(-Math.PI / 2 - 0.1, 0.05, 0));
                st.setBodyPose(new org.bukkit.util.EulerAngle(0.08, 0, 0));
                var eq = st.getEquipment();
                eq.setHelmet(new org.bukkit.inventory.ItemStack(org.bukkit.Material.ZOMBIE_HEAD));
                eq.setChestplate(leather(org.bukkit.Material.LEATHER_CHESTPLATE, 0x2E8A8A));
                eq.setLeggings(leather(org.bukkit.Material.LEATHER_LEGGINGS, 0x3A3F9C));
                eq.setBoots(leather(org.bukkit.Material.LEATHER_BOOTS, 0x3B3B3B));
            });
            s.trackEntity(a);
        }
    }

    /** Einhörner auf den Hügeln (außerhalb des Rings): weiße Pferde ohne KI mit leuchtendem Horn. */
    private static void unicorns(SlotInstance s) {
        for (int[] m : s.built().marker("einhorn")) {
            Location l = s.rel(m[0] + 0.5, m[1], m[2] + 0.5);
            float yaw = s.random.nextFloat() * 360f;
            l.setYaw(yaw);
            org.bukkit.entity.Horse h = s.world().spawn(l, org.bukkit.entity.Horse.class, e -> {
                e.setPersistent(false);
                e.setInvulnerable(true);
                e.setAI(false);
                e.setSilent(true);
                e.setCollidable(false);
                e.setRemoveWhenFarAway(false);
                e.setColor(org.bukkit.entity.Horse.Color.WHITE);
                e.setStyle(org.bukkit.entity.Horse.Style.NONE);
                e.setAdult();
            });
            s.trackEntity(h);
            // Horn: Endstab als Block-Anzeige vor dem Kopf, schräg nach vorn geneigt
            double rad = Math.toRadians(yaw);
            org.bukkit.util.Vector fwd = new org.bukkit.util.Vector(-Math.sin(rad), 0, Math.cos(rad));
            Location hl = l.clone().add(fwd.clone().multiply(1.05)).add(0, 2.05, 0);
            hl.setYaw(yaw);
            hl.setPitch(0);
            org.bukkit.entity.BlockDisplay horn = s.world().spawn(hl, org.bukkit.entity.BlockDisplay.class, d -> {
                d.setPersistent(false);
                d.setBlock(org.bukkit.Bukkit.createBlockData("minecraft:end_rod[facing=up]"));
                d.setBrightness(new org.bukkit.entity.Display.Brightness(15, 15));
                d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(-0.25f, 0f, -0.25f),
                        new org.joml.Quaternionf().rotateX((float) Math.toRadians(40)), new org.joml.Vector3f(0.5f, 0.75f, 0.5f), new org.joml.Quaternionf()));
            });
            s.trackEntity(horn);
        }
    }

    private static org.bukkit.inventory.ItemStack leather(org.bukkit.Material m, int rgb) {
        org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(m);
        it.editMeta(org.bukkit.inventory.meta.LeatherArmorMeta.class, meta -> meta.setColor(org.bukkit.Color.fromRGB(rgb)));
        return it;
    }

    static void onTick(SlotInstance s) {
        // Platz für arena-spezifische Dauereffekte (derzeit über Ambiente-Partikel abgedeckt).
    }
}
