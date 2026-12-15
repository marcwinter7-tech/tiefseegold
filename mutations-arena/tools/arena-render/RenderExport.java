import de.marc.arena.arena.build.ArenaDesign;
import de.marc.arena.arena.build.BuiltArena;
import de.marc.arena.arena.build.Canvas;
import de.marc.arena.arena.build.Designs;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Offline-Export der Arena-Baupläne für den Renderer (ohne Server, ohne Bukkit im Klassenpfad).
 * Aufruf: java RenderExport <ausgabe-verzeichnis> [id ...]
 * Schreibt je Arena <id>.txt (Kopfzeilen, Startpunkte, Blöcke) und gibt eine Prüfübersicht aus.
 */
public class RenderExport {
    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[0]);
        Files.createDirectories(out);
        List<ArenaDesign> all = new ArrayList<>(Designs.arenas());
        if (Designs.lobby() != null) all.add(Designs.lobby());
        TreeSet<String> states = new TreeSet<>();
        for (ArenaDesign d : all) {
            if (args.length > 1 && !List.of(args).subList(1, args.length).contains(d.id())) continue;
            long t0 = System.nanoTime();
            BuiltArena b = d.create();
            long ms = (System.nanoTime() - t0) / 1_000_000;
            try (BufferedWriter w = Files.newBufferedWriter(out.resolve(d.id() + ".txt"), StandardCharsets.UTF_8)) {
                w.write("# name=" + d.displayName() + "\n");
                w.write("# description=" + d.description() + "\n");
                w.write("# biome=" + d.biome() + "\n");
                int[] sky = d.skyColors();
                w.write(String.format("# sky=%06X,%06X%n", sky[0], sky[1]));
                w.write("# radius=" + d.playRadius() + "\n");
                w.write("# hints=" + d.renderHints() + "\n");
                for (int sides = 2; sides <= 3; sides++)
                    for (int side = 0; side < sides; side++)
                        for (double[] s : b.spawns(side, sides, sides == 2 ? 2 : 1))
                            w.write("S " + s[0] + " " + s[1] + " " + s[2] + " " + side + " " + sides + "\n");
                for (int i = 0; i < b.keys.length; i++) {
                    long k = b.keys[i];
                    String s = b.palette[b.states[i]];
                    w.write(Canvas.kx(k) + " " + Canvas.ky(k) + " " + Canvas.kz(k) + " " + s + "\n");
                }
            }
            for (String s : b.palette) states.add(s);
            int trapped = b.trappedCells().size();
            System.out.printf("%-18s %7d Blöcke  %4d ms  Boden=%d  Fallen=%d  Mitte=%s%n", d.id(), b.size(), ms,
                    b.goodFloor().size(), trapped, java.util.Arrays.toString(b.centerCell()));
            if (trapped > 0) {
                StringBuilder sb = new StringBuilder("   Fallen z. B.: ");
                int n = 0;
                for (int[] c : b.trappedCells()) { if (n++ > 12) break; sb.append(java.util.Arrays.toString(c)).append(' '); }
                System.out.println(sb);
            }
            for (int sides = 2; sides <= 3; sides++)
                for (int side = 0; side < sides; side++) {
                    StringBuilder sb = new StringBuilder("   Spawn " + sides + "/" + side + ": ");
                    for (double[] s : b.spawns(side, sides, 2))
                        sb.append(String.format("(%.1f %.0f %.1f yaw %.0f) ", s[0], s[1], s[2], s[3]));
                    System.out.println(sb);
                }
            b.markers.forEach((k, v) -> System.out.println("   Marker " + k + ": " + v.size()));
        }
        Files.write(out.resolve("states.txt"), states);
    }
}
