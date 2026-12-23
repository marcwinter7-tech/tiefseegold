package de.marc.arena.arena.spezial;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Schriftzug und Blenden des Intros direkt vor der Kamera: jedes Pixelstück ist die einfarbige Hintergrundfläche eines
 * Text-Displays. Der Client bewegt und blendet sie selbst weich – so läuft alles mit voller Bildrate und bleibt in
 * jeder Auflösung gestochen scharf.
 */
final class TitleFx {

    /** Bildausschnitt im Abstand 1 bei 70° und 16:9. */
    private static final double H = 1.4004, W = 2.4896;

    private record Piece(TextDisplay d, double x, double y, double w, double h, double z, double r, double q, double col, double row, int face, boolean label, double[] last, double[][] flight) {}

    private final SceneData s;
    private final List<Piece> pieces = new ArrayList<>();
    private final double px;
    private final int cols, rows;
    /** Wort je Spalte (beim Titan schlägt Wort für Wort ein). */
    private final int[] word;
    private boolean fading;
    private TextDisplay veil;

    TitleFx(SceneData s) {
        this.s = s;
        rows = s.title.length;
        cols = s.title[0].length();
        word = new int[cols + 1];
        int gap = 0, w = 0;
        for (int x = 0; x < cols; x++) {
            boolean empty = true;
            for (String l : s.title) if (l.charAt(x) == '#') empty = false;
            gap = empty ? gap + 1 : 0;
            if (gap == 3) w++;
            word[x] = w;
        }
        word[cols] = w;
        px = Math.min(W * .84 / cols, H * .125 / rows);
    }

    private static double hash(int x, int y, int z) {
        double v = Math.sin(x * 127.1 + y * 311.7 + z * 74.7) * 43758.5453;
        return v - Math.floor(v);
    }

    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private static double ease(double u) { return 1 - Math.pow(1 - u, 3); }

    private static int mix(int a, int b, double t) {
        int r = 0;
        for (int sh = 16; sh >= 0; sh -= 8) r |= (int) Math.round((a >> sh & 255) * (1 - t) + (b >> sh & 255) * t) << sh;
        return r;
    }

    private static Color argb(int rgb, double a) { return Color.fromARGB((int) Math.round(255 * clamp(a)), rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255); }

    static TextDisplay quad(Location at, Consumer<TextDisplay> init) {
        return at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.text(Component.text(" "));
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setViewRange(8);
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.addScoreboardTag(SpecialScene.TAG);
            init.accept(d);
        });
    }

    /** Rechteck (Mitte cx/cy, Größe w/h) im Abstand z vor der Kamera; die Hintergrundfläche eines Leerzeichens ist 0,125 × 0,275 groß. */
    private static void place(TextDisplay d, double cx, double cy, double w, double h, double z, int dur) {
        float sx = (float) (w * z / .125), sy = (float) (h * z / .275);
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(dur);
        d.setTransformation(new Transformation(new Vector3f((float) (cx * z - .0125 * sx), (float) (cy * z - h * z / 2), (float) -z), new Quaternionf(),
                new Vector3f(sx, sy, 1), new Quaternionf()));
    }

    /** Blende vor allem anderen. */
    TextDisplay veil(Location at, int rgb, double alpha) {
        veil = quad(at, d -> { place(d, 0, 0, 9, 6, .5, 0); d.setBackgroundColor(argb(rgb, alpha)); });
        return veil;
    }

    void veil(int rgb, double alpha, int dur) {
        if (veil == null) return;
        veil.setInterpolationDelay(0);
        veil.setInterpolationDuration(dur);
        veil.setBackgroundColor(argb(rgb, alpha));
    }

    /** Alle Teile unsichtbar anlegen (kurz vor dem Auftritt). */
    List<TextDisplay> spawn(Location at) {
        double y0 = H / 2 - H * .31 + rows * px / 2, x0 = -cols * px / 2;
        int side = mix(0, s.c1, .28);
        for (int y = 0; y < rows; y++) {
            int face = mix(s.c0, s.c1, y / (double) (rows - 1));
            for (int x = 0; x < cols; x++) {
                if (s.title[y].charAt(x) != '#') continue;
                int n = 1;
                while (n < 3 && x + n < cols && s.title[y].charAt(x + n) == '#') n++;
                boolean below = false;
                for (int i = 0; i < n; i++) if (y + 1 >= rows || s.title[y + 1].charAt(x + i) != '#') below = true;
                double r = hash(x, y, 7), q = hash(x, y, 3), cx = x0 + (x + n / 2.0) * px, cy = y0 - (y + .5) * px;
                add(at, cx, cy, n * px, px * 1.02, 1, r, q, x + n / 2.0, y, face, false);
                if (below) add(at, cx + px * .12, cy - px * .8, n * px + px * .24, px * .8, 1.004, r, q, x + n / 2.0, y, side, false);
                x += n - 1;
            }
        }
        String[] L = SceneData.label();
        double lp = px * .5, lx = -L[0].length() * lp / 2, ly = y0 + lp * 14;
        for (int y = 0; y < L.length; y++) for (int x = 0; x < L[0].length(); x++) {
            if (L[y].charAt(x) != '#') continue;
            int n = 1;
            while (x + n < L[0].length() && L[y].charAt(x + n) == '#') n++;
            add(at, lx + (x + n / 2.0) * lp, ly - (y + .5) * lp, n * lp, lp * 1.02, 1, 0, 0, 0, 0, 0xFFFFFF, true);
            x += n - 1;
        }
        double lw = L[0].length() * lp;
        for (int k = -1; k <= 1; k += 2)
            add(at, k * (lw / 2 + lp * 5 + lw * .25), ly - L.length * lp / 2, lw * .5, lp, 1, k, 0, 0, 0, s.c1, true);
        // schon am Startpunkt anlegen, sonst fliegen die Teile erst vom Ziel weg
        for (Piece p : pieces) if (!p.label) letter(p, 0, 0);
        List<TextDisplay> out = new ArrayList<>();
        for (Piece p : pieces) out.add(p.d);
        return out;
    }

    private void add(Location at, double x, double y, double w, double h, double z, double r, double q, double col, double row, int face, boolean label) {
        TextDisplay d = quad(at, e -> { place(e, x, y, w, h, z, 0); e.setBackgroundColor(argb(face, 0)); });
        pieces.add(new Piece(d, x, y, w, h, z, r, q, col, row, face, label, new double[4], label || s.flight == null ? null : s.flight.get((int) row * 1000 + (int) col)));
    }

    /** @param n Ticks seit dem Auftritt */
    void tick(int n) {
        int total = (int) Math.round((s.dur - s.titleAt) * 20);
        if (n >= total - 22) {
            if (fading) return;
            fading = true;
            for (Piece p : pieces) { p.d.setInterpolationDelay(0); p.d.setInterpolationDuration(14); p.d.setBackgroundColor(argb(p.face, 0)); }
            return;
        }
        boolean bob = s.mode.equals("rise"), film = s.mode.equals("film");
        // nur Teile anfassen, die sich gerade bewegen; Ziele überlappen, damit späte Pakete nicht stocken
        int step = film ? 2 : n >= 50 ? 10 : s.mode.equals("slam") ? 2 : 4, dur = film ? 3 : n >= 50 ? 16 : s.mode.equals("slam") ? 3 : 7;
        if (n >= 80 && !bob && !film) return;
        // alle im selben Takt, sonst reißen die Buchstaben im Flug auseinander
        if (Math.floorMod(n, step) != 0) return;
        for (Piece p : pieces) {
            if (p.label) label(p, (n + dur) / 20.0, dur); else letter(p, (n + dur) / 20.0, dur);
        }
    }

    /** Merkt sich das letzte Ziel; false, wenn sich nichts mehr tut. */
    private boolean changed(Piece p, double a, double b, double c, int col) {
        double[] l = p.last;
        if (Math.abs(l[0] - a) < 1e-4 && Math.abs(l[1] - b) < 1e-4 && Math.abs(l[2] - c) < 2e-3 && l[3] == col) return false;
        l[0] = a; l[1] = b; l[2] = c; l[3] = col;
        return true;
    }

    private void label(Piece p, double t, int dur) {
        double k = clamp((t - .7) / .6), la = k * k * (3 - 2 * k);
        if (la <= 0 || !changed(p, 0, 0, la, 0)) return;
        if (p.r != 0) { // Linien wachsen nach außen
            double inner = Math.abs(p.x) - p.w / 2, w = Math.max(.0001, p.w * la);
            place(p.d, p.r * (inner + w / 2), p.y, w, p.h, p.z, dur);
        }
        p.d.setInterpolationDelay(0);
        p.d.setInterpolationDuration(dur);
        p.d.setBackgroundColor(argb(p.face, la));
    }

    private void letter(Piece p, double t, int dur) {
        if (p.flight != null) {
            double at = t * 20 / s.flightEvery;
            int i = Math.max(0, Math.min(p.flight.length - 1, (int) at)), j = Math.min(p.flight.length - 1, i + 1);
            double[] a = p.flight[i], b = p.flight[j];
            double f = Math.max(0, Math.min(1, at - i)), X = (a[0] + (b[0] - a[0]) * f) * px, Y = -(a[1] + (b[1] - a[1]) * f) * px, al = a[2] + (b[2] - a[2]) * f;
            int c = (int) (f < .5 ? a[3] : b[3]);
            if (p.z != 1) c = p.face;
            if (!changed(p, X, Y, al, c)) return;
            place(p.d, p.x + X, p.y + Y, p.w, p.h, p.z, dur);
            p.d.setBackgroundColor(argb(c, al));
            return;
        }
        double u, dx = 0, dy = 0, a, cx = p.col / cols;
        int col = p.face;
        switch (s.mode) {
            case "spiral" -> {
                u = ease(clamp((t - p.r * .5 - Math.abs(cx - .5) * .5) / 1.1));
                double k = 1 - u, an = -(k * 5 + p.r * 1.2 * k), X = p.x, Y = p.y - (H / 2 - H * .31);
                dx = (X * Math.cos(an) - Y * Math.sin(an)) * u - X;
                dy = (X * Math.sin(an) * .5 + Y * Math.cos(an)) * u - Y + k * H * .04;
                a = u;
            }
            case "rise" -> {
                u = ease(clamp((t - cx * .7) / .9));
                dy = -((1 - u) * H * .16 + Math.sin(t * 2.2 - p.col * .09) * px * .55);
                a = u;
            }
            case "rush" -> { u = ease(clamp((t - cx * .45) / .5)); dx = (1 - u) * W * .9; a = u; }
            case "burn" -> {
                u = clamp((t - (1 - p.row / rows) * .7 - p.r * .5) / .45);
                a = u > 0 ? 1 : 0;
                if (u < 1 && p.z == 1) { col = u < .5 ? 0xFFF0B0 : 0xFF8A2A; dy = (1 - u) * px * 2 * p.q; }
            }
            default -> { // drei Wörterstücke schlagen nacheinander ein
                double l = word[(int) p.col];
                u = clamp((t - l * .28) / .24);
                dy = (1 - u * u) * H * .5;
                double h = t - l * .28 - .24;
                if (h > 0) dy -= Math.sin(h * 40) * Math.exp(-h * 9) * px * 1.4;
                a = u > 0 ? 1 : 0;
            }
        }
        if (!changed(p, dx, dy, a, col)) return;
        place(p.d, p.x + dx, p.y + dy, p.w, p.h, p.z, dur);
        p.d.setBackgroundColor(argb(col, a));
    }
}
