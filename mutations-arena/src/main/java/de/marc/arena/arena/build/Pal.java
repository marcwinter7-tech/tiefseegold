package de.marc.arena.arena.build;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Gewichtete Block-Palette, z. B. Pal.of("stone_bricks", 6, "cracked_stone_bricks", 2, "mossy_stone_bricks", 2). */
public final class Pal {
    private final String[] states;
    private final int[] cumulative;
    private final int total;

    private Pal(String[] states, int[] weights) {
        this.states = states;
        this.cumulative = new int[weights.length];
        int t = 0;
        for (int i = 0; i < weights.length; i++) { t += weights[i]; cumulative[i] = t; }
        this.total = t;
    }

    /** Argumente: abwechselnd Zustand und (optional) Gewicht. */
    public static Pal of(Object... args) {
        List<String> s = new ArrayList<>();
        List<Integer> w = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            s.add((String) args[i]);
            if (i + 1 < args.length && args[i + 1] instanceof Integer weight) { w.add(weight); i++; }
            else w.add(1);
        }
        int[] wa = new int[w.size()];
        for (int i = 0; i < wa.length; i++) wa[i] = w.get(i);
        return new Pal(s.toArray(new String[0]), wa);
    }

    public String pick(Random r) {
        if (states.length == 1) return states[0];
        int v = r.nextInt(total);
        for (int i = 0; i < cumulative.length; i++) if (v < cumulative[i]) return states[i];
        return states[states.length - 1];
    }

    /** Deterministisch nach Position (für symmetrische, wiederholbare Muster). */
    public String at(int x, int y, int z) {
        if (states.length == 1) return states[0];
        long h = Noise.hash(x, y, z, 7331);
        int v = (int) Math.floorMod(h, (long) total);
        for (int i = 0; i < cumulative.length; i++) if (v < cumulative[i]) return states[i];
        return states[states.length - 1];
    }

    public String first() { return states[0]; }
}
