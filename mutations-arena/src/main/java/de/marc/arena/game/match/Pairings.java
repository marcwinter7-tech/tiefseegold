package de.marc.arena.game.match;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Round-Robin der Duell-Paarungen bei 4 Lebenden (FFA). Es gibt drei mögliche Aufteilungen;
 * sie werden in zufälliger Reihenfolge durchlaufen, dieselbe nie zweimal hintereinander.
 */
public final class Pairings {

    private static final int[][] SPLITS = {
            {0, 1, 2, 3},
            {0, 2, 1, 3},
            {0, 3, 1, 2},
    };

    private final Random random;
    private final List<Integer> queue = new ArrayList<>();
    private int last = -1;

    public Pairings(Random random) { this.random = random; }

    /** Indizes in die Liste der 4 lebenden Seiten: [a, b, c, d] = Duell a-b und c-d. */
    public int[] next() {
        if (queue.isEmpty()) {
            List<Integer> order = new ArrayList<>(List.of(0, 1, 2));
            Collections.shuffle(order, random);
            if (order.get(0) == last) Collections.swap(order, 0, 1 + random.nextInt(2));
            queue.addAll(order);
        }
        last = queue.remove(0);
        return SPLITS[last];
    }
}
