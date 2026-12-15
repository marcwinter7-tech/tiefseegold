package de.marc.arena.arena.build;

/**
 * Reine String-Klassifizierung von Blockzuständen (ohne Bukkit), damit Bau- und Prüfcode auch
 * offline laufen kann. Zustände haben die Form "name[prop=wert,...]" (mit oder ohne "minecraft:").
 */
public final class Blocks {
    private Blocks() {}

    public static String name(String state) {
        if (state == null) return "air";
        int i = state.indexOf('[');
        String n = i < 0 ? state : state.substring(0, i);
        return n.startsWith("minecraft:") ? n.substring(10) : n;
    }

    public static String prop(String state, String key) {
        if (state == null) return null;
        int i = state.indexOf('[');
        if (i < 0) return null;
        String body = state.substring(i + 1, state.length() - 1);
        for (String kv : body.split(",")) {
            int e = kv.indexOf('=');
            if (e > 0 && kv.substring(0, e).equals(key)) return kv.substring(e + 1);
        }
        return null;
    }

    /** Setzt/ersetzt eine Eigenschaft im Zustands-String. */
    public static String withProp(String state, String key, String value) {
        int i = state.indexOf('[');
        if (i < 0) return state + "[" + key + "=" + value + "]";
        String head = state.substring(0, i);
        String body = state.substring(i + 1, state.length() - 1);
        StringBuilder sb = new StringBuilder(head).append('[');
        boolean found = false, first = true;
        for (String kv : body.split(",")) {
            if (kv.isEmpty()) continue;
            int e = kv.indexOf('=');
            String k = kv.substring(0, e);
            if (!first) sb.append(',');
            first = false;
            if (k.equals(key)) { sb.append(k).append('=').append(value); found = true; }
            else sb.append(kv);
        }
        if (!found) { if (!first) sb.append(','); sb.append(key).append('=').append(value); }
        return sb.append(']').toString();
    }

    public static boolean isAir(String s) {
        String n = name(s);
        return n.equals("air") || n.equals("cave_air") || n.equals("void_air");
    }

    public static boolean isLiquid(String s) {
        String n = name(s);
        return n.equals("water") || n.equals("lava") || n.equals("bubble_column");
    }

    public static boolean isWater(String s) {
        String n = name(s);
        return n.equals("water") || n.equals("bubble_column") || n.equals("kelp") || n.equals("kelp_plant")
                || n.equals("seagrass") || n.equals("tall_seagrass") || "true".equals(prop(s, "waterlogged"));
    }

    /** Gefährlicher Untergrund (kein Spawn, kein Goldhaufen). */
    public static boolean isHazard(String s) {
        String n = name(s);
        return n.equals("lava") || n.equals("magma_block") || n.equals("fire") || n.equals("soul_fire")
                || n.endsWith("campfire") || n.equals("cactus") || n.equals("powder_snow")
                || n.equals("sweet_berry_bush") || n.equals("pointed_dripstone") || n.equals("wither_rose");
    }

    /** Kann man durch diesen Block hindurchlaufen (keine Kollision)? */
    public static boolean isPassable(String s) {
        if (s == null || isAir(s)) return true;
        String n = name(s);
        if (n.equals("snow")) {
            String l = prop(s, "layers");
            return l == null || l.equals("1") || l.equals("2");
        }
        return n.endsWith("_carpet") || n.equals("short_grass") || n.equals("tall_grass") || n.equals("fern")
                || n.equals("large_fern") || n.endsWith("_sapling") || n.equals("dead_bush") || n.equals("vine")
                || n.equals("glow_lichen") || n.equals("sculk_vein") || n.endsWith("torch") || n.endsWith("_button")
                || n.endsWith("_pressure_plate") || n.equals("rail") || isFlower(n) || n.equals("seagrass")
                || n.equals("tall_seagrass") || n.equals("kelp") || n.equals("kelp_plant") || n.endsWith("_coral")
                || n.endsWith("_coral_fan") || n.endsWith("_coral_wall_fan") || n.equals("hanging_roots")
                || n.equals("cave_vines") || n.equals("cave_vines_plant") || n.equals("spore_blossom")
                || n.equals("brown_mushroom") || n.equals("red_mushroom") || n.equals("crimson_roots")
                || n.equals("warped_roots") || n.equals("nether_sprouts") || n.equals("crimson_fungus")
                || n.equals("warped_fungus") || n.equals("weeping_vines") || n.equals("weeping_vines_plant")
                || n.equals("twisting_vines") || n.equals("twisting_vines_plant") || n.equals("sugar_cane")
                || n.equals("pale_hanging_moss") || n.equals("leaf_litter") || n.equals("pink_petals")
                || n.equals("wildflowers") || n.equals("bush") || n.equals("firefly_bush") || n.equals("short_dry_grass")
                || n.equals("tall_dry_grass") || n.endsWith("_wall_banner") || n.endsWith("_wall_sign")
                || n.endsWith("_sign") || n.equals("light") || n.equals("structure_void") || n.equals("water")
                || n.equals("bubble_column") || n.equals("lava") || n.equals("fire") || n.equals("soul_fire")
                || n.equals("cobweb") || n.equals("tripwire") || n.equals("lever") || n.equals("ladder")
                || n.equals("small_dripleaf") || n.equals("sea_pickle") && "false".equals(prop(s, "waterlogged"));
    }

    public static boolean isFlower(String n) {
        return switch (n) {
            case "dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip",
                 "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "wither_rose",
                 "sunflower", "lilac", "rose_bush", "peony", "torchflower", "pitcher_plant", "open_eyeblossom",
                 "closed_eyeblossom", "cactus_flower" -> true;
            default -> false;
        };
    }

    /** Fester, voller Würfel (für Verbindungen von Zäunen/Mauern/Scheiben und für Sichtprüfung). */
    public static boolean isFullCube(String s) {
        if (s == null || isAir(s) || isLiquid(s) || isPassable(s)) return false;
        String n = name(s);
        if (n.endsWith("_stairs") || n.endsWith("_slab") || n.endsWith("_fence") || n.endsWith("_fence_gate")
                || n.endsWith("_wall") || n.endsWith("_pane") || n.equals("iron_bars") || n.endsWith("_door")
                || n.endsWith("_trapdoor") || n.contains("lantern") && !n.equals("sea_lantern") && !n.equals("jack_o_lantern")
                || n.endsWith("chain") || n.equals("end_rod") || n.endsWith("candle") || n.contains("candle_")
                || n.endsWith("_head") || n.endsWith("_skull") || n.startsWith("potted_") || n.equals("flower_pot")
                || n.endsWith("_bed") || n.endsWith("chest") || n.equals("enchanting_table") || n.equals("conduit")
                || n.equals("anvil") || n.equals("bell") || n.equals("lectern") || n.equals("grindstone")
                || n.equals("cauldron") || n.equals("brewing_stand") || n.equals("lightning_rod") || n.endsWith("_rod")
                || n.equals("pointed_dripstone") || n.endsWith("amethyst_bud") || n.equals("amethyst_cluster")
                || n.equals("snow") || n.equals("lily_pad") || n.equals("cactus") || n.equals("bamboo")
                || n.equals("big_dripleaf") || n.equals("big_dripleaf_stem") || n.equals("azalea")
                || n.equals("flowering_azalea") || n.equals("decorated_pot") || n.equals("sea_pickle")
                || n.equals("scaffolding") || n.equals("hopper") || n.equals("stonecutter") || n.endsWith("_banner")
                || n.equals("daylight_detector") || n.equals("cake") || n.equals("dirt_path") || n.equals("farmland")
                || n.equals("chorus_plant") || n.equals("chorus_flower") || n.equals("heavy_core") || n.equals("vault")
                || n.equals("trial_spawner") || n.equals("spawner") || n.endsWith("_shelf") || n.equals("mud")
                || n.equals("soul_sand") || n.equals("composter") || n.endsWith("_wall_fan") || n.endsWith("_fan")
                || n.equals("frogspawn") || n.equals("turtle_egg") || n.equals("sniffer_egg") || n.equals("dragon_egg")
                || n.equals("end_portal_frame") || n.equals("ender_chest")) {
            return false;
        }
        return true;
    }

    /** Lichtdurchlässige volle Blöcke (Glas, Eis, Blätter) – für die Darstellung relevant, nicht für Kollision. */
    public static boolean isTransparentCube(String s) {
        String n = name(s);
        return n.endsWith("glass") || n.equals("ice") || n.endsWith("_leaves") || n.equals("slime_block")
                || n.equals("honey_block") || n.equals("barrier");
    }

    /** Fester Boden, auf dem man stehen kann (keine Gefahr, kein Wasser). */
    public static boolean isStandable(String s) {
        if (s == null || isPassable(s) || isLiquid(s) || isHazard(s)) return false;
        String n = name(s);
        if ("true".equals(prop(s, "waterlogged")) && !n.endsWith("_slab") && !n.endsWith("_stairs")) return false;
        // Auf dünnen Pfosten, Laternen, Kerzen usw. soll niemand starten.
        return !(n.endsWith("_fence") || n.endsWith("_wall") || n.endsWith("_pane") || n.equals("iron_bars")
                || n.contains("lantern") && !n.equals("sea_lantern") || n.endsWith("chain") || n.equals("end_rod")
                || n.contains("candle") || n.endsWith("_rod") || n.endsWith("_head") || n.endsWith("_skull")
                || n.startsWith("potted_") || n.equals("flower_pot") || n.endsWith("amethyst_bud")
                || n.equals("amethyst_cluster") || n.equals("bamboo") || n.endsWith("_banner") || n.equals("bell")
                || n.equals("brewing_stand") || n.equals("conduit") || n.equals("big_dripleaf_stem"));
    }
}
