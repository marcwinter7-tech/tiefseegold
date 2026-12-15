package de.marc.arena.game.match;

import de.marc.arena.game.util.Text;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Goldhaufen in einer Arena: schwebender, rotierender Goldblock mit Partikeln und Lichtsäule. */
public final class GoldPile {

    private final Bout bout;
    private final Location location;
    private final ItemDisplay item;
    private final TextDisplay label;
    private int age;
    private boolean collected;

    public GoldPile(Bout bout, Location ground, int amount) {
        this.bout = bout;
        this.location = ground.clone().add(0, 0.9, 0);
        this.item = location.getWorld().spawn(location, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.GOLD_BLOCK));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(0.6f, 0.6f, 0.6f), new AxisAngle4f()));
            d.setBillboard(Display.Billboard.FIXED);
            d.setGlowing(true);
            d.setGlowColorOverride(Color.fromRGB(0xFFD700));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTeleportDuration(2);
            d.setPersistent(false);
        });
        this.label = location.getWorld().spawn(location.clone().add(0, 0.9, 0), TextDisplay.class, d -> {
            d.text(Text.mm("<gold><bold>GOLDHAUFEN</bold>\n<yellow>+" + amount + " Gold"));
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setSeeThrough(true);
            d.setPersistent(false);
        });
        location.getWorld().playSound(location, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 0.6f);
        location.getWorld().playSound(location, Sound.ENTITY_PLAYER_LEVELUP, 1.5f, 1.4f);
    }

    public Bout bout() { return bout; }
    public Location location() { return location; }
    public boolean collected() { return collected; }

    public void tick() {
        if (collected) return;
        age++;
        if (item.isValid()) {
            Location l = location.clone().add(0, Math.sin(age / 8.0) * 0.15, 0);
            l.setYaw((age * 6) % 360);
            item.teleport(l);
        }
        if (age % 4 == 0) {
            location.getWorld().spawnParticle(Particle.WAX_ON, location, 4, 0.4, 0.4, 0.4, 0.5);
            location.getWorld().spawnParticle(Particle.DUST, location.clone().add(0, 0.3, 0), 3, 0.3, 0.3, 0.3, 0,
                    new Particle.DustOptions(Color.fromRGB(0xFFD700), 1.4f));
        }
        if (age % 10 == 0) {
            for (double y = 0; y < 12; y += 0.8) {
                location.getWorld().spawnParticle(Particle.END_ROD, location.clone().add(0, y, 0), 1, 0.05, 0.1, 0.05, 0);
            }
        }
    }

    /** Spieler sammelt ein, wenn nah genug. */
    public boolean inReach(Player p) {
        return !collected && p.getWorld() == location.getWorld() && p.getLocation().distanceSquared(location) < 2.6;
    }

    public void collect(Player p) {
        collected = true;
        location.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, location, 50, 0.4, 0.6, 0.4, 0.4);
        location.getWorld().playSound(location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.5f, 0.8f);
        location.getWorld().playSound(location, Sound.BLOCK_NOTE_BLOCK_BELL, 1.5f, 1.2f);
        remove();
    }

    public void remove() {
        if (item.isValid()) item.remove();
        if (label.isValid()) label.remove();
    }
}
