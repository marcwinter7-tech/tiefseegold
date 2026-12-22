package de.marc.arena.game.ui;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

/**
 * Vulkan hinter der Drachenzitadelle: Kraterglut, aufquellende Aschesäule, Ausbrüche mit Lavabomben und Vulkanblitzen.
 * Wie der Drache sitzen alle Teile am Drachenherz und werden nur über ihre Transformation verschoben.
 */
final class CitadelVolcano {

    private static final int STEP = 30;

    private final Location anchor;
    private final Vector3f top;
    private final float r;           // Kraterradius
    private final Random rnd;
    private final ItemDisplay glow;
    private final ItemDisplay[] smoke, ember;
    private final BlockDisplay[] bombs = new BlockDisplay[9];
    private final Vector3f[] pos = new Vector3f[bombs.length], vel = new Vector3f[bombs.length];
    private int nextEruption, flight;
    private long t;

    CitadelVolcano(CitadelDragon parts, Location anchor, Vector3f top, float craterRadius, int index, String tag) {
        this.anchor = anchor;
        this.top = top;
        this.r = craterRadius;
        this.rnd = new Random(index * 31L + 5);
        this.nextEruption = 80 + index * 130;
        glow = parts.item("cit_glow", 15);
        CitadelDragon.move(glow, new Vector3f(top).add(0, r * 0.4f, 0), face(top), r * 1.9f, 0);
        smoke = new ItemDisplay[20];
        ember = new ItemDisplay[8];
        for (int i = 0; i < smoke.length; i++) smoke[i] = parts.item("cit_smoke_" + i % 3, 11);
        for (int i = 0; i < ember.length; i++) ember[i] = parts.item("cit_ember_" + i % 3, 13);
        for (int i = 0; i < bombs.length; i++) {
            Material m = i % 3 == 0 ? Material.MAGMA_BLOCK : i % 3 == 1 ? Material.SHROOMLIGHT : Material.BLACKSTONE;
            bombs[i] = anchor.getWorld().spawn(anchor, BlockDisplay.class, d -> {
                d.setBlock(m.createBlockData());
                d.setPersistent(false);
                d.addScoreboardTag(tag);
                d.setViewRange(8f);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTransformation(new Transformation(new Vector3f(top), new Quaternionf(), new Vector3f(0.001f, 0.001f, 0.001f), new Quaternionf()));
            });
        }
        puffs(smoke, 700, 5.2f, 80, 0);
        puffs(ember, 280, 3.4f, 20, 0);
    }

    /** Fläche zur Burg drehen (die Bilder liegen weit weg, eine echte Kameradrehung ist nicht nötig). */
    static Quaternionf face(Vector3f p) {
        return new Quaternionf().rotateY((float) Math.atan2(-p.x, -p.z)).rotateX((float) Math.atan2(p.y, Math.sqrt(p.x * p.x + p.z * p.z)));
    }

    /** Wolken wandern im Kreis: aus dem Krater auf, werden größer, treiben mit dem Wind ab und lösen sich auf. */
    private void puffs(ItemDisplay[] ds, int period, float size, float rise, int duration) {
        for (int i = 0; i < ds.length; i++) {
            double a = ((t + (long) i * period / ds.length) % period) / (double) period;
            boolean fresh = a * period < STEP;
            double w = a * a;
            Vector3f p = new Vector3f(top).add((float) (Math.sin(i * 2.4) * r * 0.45 + w * rise * 0.8), (float) (Math.pow(a, 0.8) * rise * Math.min(1.25, r / 11f)), (float) (Math.cos(i * 1.7) * r * 0.4 + w * rise * 0.18));
            float s = (float) (r / 12f * size * (0.55 + 1.35 * Math.sqrt(a)));
            if (a > 0.8) s *= (float) Math.max(0.001, (1 - a) / 0.2);
            if (fresh) s = 0.001f;
            CitadelDragon.move(ds[i], p, face(p).rotateZ((float) (i * 1.9 + a * 1.4)), Math.max(0.001f, s), fresh ? 0 : duration);
        }
    }

    void tick() {
        t++;
        World w = anchor.getWorld();
        if (t % STEP == 0) {
            puffs(smoke, 700, 5.2f, 80, STEP);
            puffs(ember, 280, 3.4f, 20, STEP);
        }
        if (t % 50 == 0) CitadelDragon.move(glow, new Vector3f(top).add(0, r * 0.4f, 0), face(top), r * (t % 100 == 0 ? 1.75f : 2.05f), 50);
        Location crater = anchor.clone().add(top.x, top.y, top.z);
        if (t % 4 == 0) {
            w.spawnParticle(Particle.LAVA, crater, 3, r * 0.4, 1, r * 0.4, 0, null, true);
            w.spawnParticle(Particle.CAMPFIRE_SIGNAL_SMOKE, crater, 1, r * 0.4, 1, r * 0.4, 0.02, null, true);
        }
        if (--nextEruption <= 0) {
            nextEruption = 260 + rnd.nextInt(260);
            flight = 1;
            for (int i = 0; i < bombs.length; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, h = 0.25 + rnd.nextDouble() * 0.55;
                pos[i] = new Vector3f(top);
                vel[i] = new Vector3f((float) (Math.cos(a) * h), 1.35f + rnd.nextFloat() * 0.75f, (float) (Math.sin(a) * h));
                bomb(i, 0);
            }
            w.spawnParticle(Particle.FLAME, crater, 60, r * 0.3, 2, r * 0.3, 0.35, null, true);
            if (rnd.nextInt(3) == 0) w.strikeLightningEffect(crater.clone().add(0, 4, 0));
            for (Player p : w.getPlayers()) if (p.getLocation().distanceSquared(anchor) < 130 * 130) {
                Location ear = p.getLocation().add(top.x * 0.1, 2, top.z * 0.1);
                p.playSound(ear, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.AMBIENT, 0.35f, 0.5f);
                p.playSound(ear, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.AMBIENT, 0.25f, 0.5f);
            }
        }
        if (flight > 0 && ++flight % 3 == 0) {
            for (int i = 0; i < bombs.length; i++) {
                for (int k = 0; k < 3; k++) { vel[i].y -= 0.034f; pos[i].add(vel[i]); }
                bomb(i, 4);
                if (flight % 6 == 0) w.spawnParticle(Particle.FLAME, anchor.clone().add(pos[i].x, pos[i].y, pos[i].z), 2, 0.4, 0.4, 0.4, 0.01, null, true);
            }
            if (flight > 120) {
                flight = 0;
                for (int i = 0; i < bombs.length; i++) { pos[i].set(top); bomb(i, 0); }
            }
        }
    }

    private void bomb(int i, int duration) {
        float s = flight <= 1 ? 0.001f : flight > 105 ? 0.001f : 1.3f + i % 4 * 0.5f;
        Quaternionf q = new Quaternionf().rotateXYZ(flight * 0.09f + i, flight * 0.07f, i);
        Vector3f c = q.transform(new Vector3f(-s / 2, -s / 2, -s / 2)).add(pos[i]);
        BlockDisplay d = bombs[i];
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(duration);
        d.setTransformation(new Transformation(c, q, new Vector3f(s, s, s), new Quaternionf()));
    }
}
