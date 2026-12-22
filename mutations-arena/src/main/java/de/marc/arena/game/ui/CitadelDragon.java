package de.marc.arena.game.ui;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Glutdrache der Drachenzitadelle: Aufbau und Bewegung wie der Enderdrache (Hals- und Schwanzglieder folgen der
 * Flugbahn, zweigelenkige Flügel, Kiefer), aber rund dreimal so groß und mit eigener Glut-Textur aus dem Pack.
 * Alle Teile sind Displays an einem festen Punkt und werden nur über ihre Transformation bewegt – dadurch ruckelt
 * nichts und der Drache bleibt auch weit weg von der Burg sichtbar.
 */
final class CitadelDragon {

    static final float SIZE = 2.9f;
    private static final float PX = SIZE / 16f;       // ein Vanilla-Modellpixel in Blöcken
    private static final int NECK = 5, TAIL = 12, STEP = 2;
    private static final float PI = (float) Math.PI;

    /** Gelenk im Vanilla-Modellraum (y zeigt nach unten, vorn = -z). */
    private record Joint(Vector3f pos, Quaternionf rot) {
        Joint child(float x, float y, float z, float rx, float ry, float rz) {
            Vector3f p = rot.transform(new Vector3f(x, y, z)).add(pos);
            return new Joint(p, new Quaternionf(rot).rotateZYX(rz, ry, rx));
        }
    }

    private final Location anchor;
    private final String tag;
    private final List<Entity> all;
    private final ItemDisplay head, jaw, body, wingL, wingR, tipL, tipR;
    private final ItemDisplay[] neck = new ItemDisplay[NECK], tail = new ItemDisplay[TAIL], legs = new ItemDisplay[12];
    private final ItemDisplay[] fire = new ItemDisplay[14];
    private final int[] fireAge = new int[fire.length];
    private final Vector3f[] firePos = new Vector3f[fire.length], fireDir = new Vector3f[fire.length];
    private double u;            // Weg auf der Bahn (Winkel)
    private long t;
    private int breath;
    private float jawOpen, flapAmp = 1;
    private double flapPhase;

    CitadelDragon(Location anchor, String tag, List<Entity> all) {
        this.anchor = anchor;
        this.tag = tag;
        this.all = all;
        head = part("head"); jaw = part("jaw"); body = part("body");
        wingL = part("wing_l"); wingR = part("wing_r"); tipL = part("tip_l"); tipR = part("tip_r");
        for (int i = 0; i < NECK; i++) neck[i] = part("neck");
        for (int i = 0; i < TAIL; i++) tail[i] = part("neck");
        String[] l = {"fleg", "flegtip", "ffoot", "hleg", "hlegtip", "hfoot"};
        for (int i = 0; i < 12; i++) legs[i] = part(l[i % 6]);
        for (int i = 0; i < fire.length; i++) {
            fire[i] = item("cit_fire_" + i % 3, 15);
            fireAge[i] = 99;
        }
        tick();
    }

    private ItemDisplay part(String name) { return item("cit_dragon_" + name, 9); }

    ItemDisplay item(String model, int light) {
        ItemStack st = new ItemStack(Material.PAPER);
        ItemMeta im = st.getItemMeta();
        im.setItemModel(new NamespacedKey("mutationsarena", model));
        st.setItemMeta(im);
        ItemDisplay d = anchor.getWorld().spawn(anchor, ItemDisplay.class, e -> {
            e.setVisibleByDefault(false);
            e.setPersistent(false);
            e.addScoreboardTag(tag);
            e.setItemStack(st);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setBrightness(new Display.Brightness(light, light));
            e.setViewRange(8f);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.001f, 0.001f, 0.001f), new Quaternionf()));
        });
        all.add(d);
        return d;
    }

    // ------------------------------------------------------------------ Flugbahn

    /** Große, leicht schwankende Schleife um die Burg; hebt und senkt sich, kommt dabei nie an die Türme. */
    static Vector3f path(double a) {
        double r = 60 + Math.sin(a * 2 + 0.6) * 9;
        double y = 42 + Math.sin(a * 3) * 9 + Math.sin(a * 1.0) * 5;
        return new Vector3f((float) (Math.cos(a) * r), (float) y, (float) (Math.sin(a) * r));
    }

    /** Blickrichtung an einer Bahnstelle: {Gierwinkel, Steigung}. */
    private static float[] heading(double a) {
        Vector3f d = path(a + 0.004).sub(path(a - 0.004)).normalize();
        return new float[]{(float) Math.atan2(-d.x, -d.z), (float) Math.asin(d.y)};
    }

    private static float wrap(float x) { return (float) Math.atan2(Math.sin(x), Math.cos(x)); }

    // ------------------------------------------------------------------ Animation

    void tick() {
        t++;
        if (t % STEP != 1 && t > 1) return;
        double speed = 0.62 * STEP;                               // Blöcke je Schritt
        double dl = path(u + 0.001).distance(path(u)) / 0.001;    // Blöcke je Winkel
        u += speed / dl;
        float[] h = heading(u);
        // Steigen = kräftig schlagen, Sinken = gleiten
        float want = h[1] > -0.03f ? 1f : 0.28f;
        flapAmp += (want - flapAmp) * 0.05f;
        flapPhase += Math.PI * 2 * STEP / (h[1] > 0.12 ? 40.0 : 50.0);
        float f = (float) flapPhase;
        float roll = Math.max(-0.5f, Math.min(0.5f, wrap(heading(u + 0.05)[0] - heading(u - 0.05)[0]) * 3.2f));

        Vector3f base = path(u).add(0, (float) (-Math.sin(f) * 0.55 * flapAmp), 0);
        Quaternionf world = new Quaternionf().rotateY(h[0]).rotateX(h[1]).rotateZ(roll);
        float k = (float) (0.1 * Math.sin(f - 1));

        // Hals und Kopf: Biegung aus der Bahn vor dem Körper
        Joint root = new Joint(new Vector3f(0, -14, -8), new Quaternionf());
        Vector3f p = new Vector3f(0, 20, -12);
        for (int i = 0; i < NECK; i++) {
            float[] s = heading(u + (12 + 10 * i) * PX / dl);
            float ry = -wrap(s[0] - h[0]) * 1.3f, rx = -(s[1] - h[1]) + (float) Math.cos(i * 0.45 + f) * 0.13f * flapAmp - 0.10f + i * 0.05f;
            put(neck[i], root.child(p.x, p.y, p.z, rx, ry, 0), base, world);
            p.y += Math.sin(rx) * 10; p.z -= Math.cos(ry) * Math.cos(rx) * 10; p.x -= Math.sin(ry) * Math.cos(rx) * 10;
        }
        float[] s = heading(u + 66 * PX / dl);
        boolean fireNow = breath > 0;
        Joint hd = root.child(p.x, p.y, p.z, -(s[1] - h[1]) + 0.10f + (fireNow ? 0.12f : 0), -wrap(s[0] - h[0]) * 1.4f, 0);
        put(head, hd, base, world);
        jawOpen += ((fireNow ? 0.85f : 0.12f + 0.10f * (float) (Math.sin(f) + 1)) - jawOpen) * 0.3f;
        put(jaw, hd.child(0, 4, -8, jawOpen, 0, 0), base, world);

        // Rumpf (Drehpunkt in der Körpermitte), Flügel, Beine
        Joint b = root.child(0, 4, 8, 0, 0, 0);
        put(body, b.child(0, 0, 16, 0, 0, 0), base, world);
        for (int side = 0; side < 2; side++) {
            float g = side == 0 ? 1 : -1;
            float wx = 0.125f - (float) Math.cos(f) * 0.2f * flapAmp;
            float wz = -((float) Math.sin(f) * flapAmp + 0.125f) * 0.8f + (1 - flapAmp) * 0.12f;
            float tz = ((float) Math.sin(f + 2) * flapAmp + 0.5f) * 0.75f - (1 - flapAmp) * 0.25f;
            Joint wing = b.child(12 * g, 5, 2, wx, -0.25f * g, wz * g);
            Joint tip = wing.child(56 * g, 0, 0, 0, 0, tz * g);
            put(side == 0 ? wingL : wingR, wing.child(28 * g, 0, 28, 0, 0, 0), base, world);
            put(side == 0 ? tipL : tipR, tip.child(28 * g, 0, 28, 0, 0, 0), base, world);
            Joint fl = b.child(12 * g, 20, 2, 1.3f + k, 0, 0), ft = fl.child(0, 20, -1, -0.5f - k, 0, 0);
            put(legs[side * 6], fl, base, world);
            put(legs[side * 6 + 1], ft, base, world);
            put(legs[side * 6 + 2], ft.child(0, 23, 0, 0.75f + k, 0, 0), base, world);
            Joint hl = b.child(16 * g, 16, 42, 1.0f + k, 0, 0), ht = hl.child(0, 32, -4, 0.5f + k, 0, 0);
            put(legs[side * 6 + 3], hl, base, world);
            put(legs[side * 6 + 4], ht, base, world);
            put(legs[side * 6 + 5], ht.child(0, 31, 4, 0.75f + k, 0, 0), base, world);
        }
        // Schwanz: folgt der Bahn hinter dem Körper und schwingt nach
        p.set(0, 10, 60);
        for (int i = 0; i < TAIL; i++) {
            float[] q = heading(u - (60 + 10 * i) * PX / dl);
            float ry = -wrap(q[0] - h[0]) * 1.2f + (float) Math.sin(t * 0.045 - i * 0.38) * 0.035f * i;
            float rx = (q[1] - h[1]) + (float) Math.sin(i * 0.45 + f) * 0.05f * (i + 1) * 0.55f * flapAmp;
            put(tail[i], root.child(p.x, p.y, p.z, rx, ry + PI, 0), base, world);
            p.y += Math.sin(rx) * 10; p.z -= Math.cos(ry + PI) * Math.cos(rx) * 10; p.x -= Math.sin(ry + PI) * Math.cos(rx) * 10;
        }
        breathe(hd, base, world, h);
        if (flapAmp > 0.7 && Math.sin(f) > 0 && Math.sin(f - Math.PI * 2 * STEP / 50.0) <= 0)
            anchor.getWorld().playSound(at(base), Sound.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.AMBIENT, 3.2f, 0.75f);
    }

    private Location at(Vector3f v) { return anchor.clone().add(v.x, v.y, v.z); }

    /** Modellraum → Welt: Modell steht kopfüber (Drehung um z), Item-Displays drehen zusätzlich um y. */
    private void put(ItemDisplay d, Joint j, Vector3f base, Quaternionf world) {
        Vector3f p = world.transform(new Vector3f(-j.pos.x, -j.pos.y, j.pos.z).mul(PX)).add(base);
        Quaternionf q = new Quaternionf(world).rotateZ(PI).mul(j.rot).rotateZ(-PI).rotateY(PI);
        move(d, p, q, SIZE * 2, STEP + 1);
    }

    static void move(ItemDisplay d, Vector3f p, Quaternionf q, float scale, int duration) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(duration);
        d.setTransformation(new Transformation(p, q.normalize(), new Vector3f(scale, scale, scale), new Quaternionf()));
    }

    // ------------------------------------------------------------------ Feueratem

    private void breathe(Joint hd, Vector3f base, Quaternionf world, float[] h) {
        if (breath <= 0 && t % 420 < STEP) {
            breath = 46;
            anchor.getWorld().playSound(at(base), Sound.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.AMBIENT, 3.5f, 0.8f);
        }
        Joint mouth = hd.child(0, 3, -20, 0, 0, 0);
        Vector3f m = world.transform(new Vector3f(-mouth.pos.x, -mouth.pos.y, mouth.pos.z).mul(PX)).add(base);
        if (breath > 0) {
            breath--;
            if (breath < 40) for (int i = 0; i < fire.length; i++) if (fireAge[i] >= 12) {
                fireAge[i] = 0;
                firePos[i] = new Vector3f(m);
                fireDir[i] = world.transform(new Vector3f((float) (Math.random() - 0.5) * 0.16f, -0.2f + (float) (Math.random() - 0.5) * 0.12f, -1)).normalize().mul(2.3f);
                move(fire[i], new Vector3f(m), new Quaternionf(), 0.5f, 0);
                break;
            }
            if (breath % 12 == 0) anchor.getWorld().playSound(at(m), Sound.ENTITY_BLAZE_SHOOT, SoundCategory.AMBIENT, 2.5f, 0.55f);
        }
        for (int i = 0; i < fire.length; i++) {
            if (fireAge[i] >= 12) continue;
            int a = ++fireAge[i];
            if (a == 1) continue;
            firePos[i].add(fireDir[i]);
            fireDir[i].mul(0.93f);
            float size = a < 9 ? 0.6f + a * 0.32f : Math.max(0.001f, 3.4f - (a - 8) * 0.85f);
            move(fire[i], firePos[i], CitadelVolcano.face(firePos[i]).rotateZ(i * 1.3f + a * 0.06f), a >= 12 ? 0.001f : size, STEP + 1);
            if (a % 4 == 0) anchor.getWorld().spawnParticle(Particle.LARGE_SMOKE, at(firePos[i]), 2, 1, 1, 1, 0.02, null, true);
        }
    }
}
