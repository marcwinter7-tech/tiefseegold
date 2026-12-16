package de.marc.arena.arena.event;

import de.marc.arena.arena.SlotInstance;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * Arena-Laune „Kopfgeld“: ein Spieler mit Kill-Serie leuchtet durch Wände, über ihm schwebt „♛ KOPFGELD“.
 * Das Spielmodul zahlt dem, der ihn ausschaltet, das Kopfgeld (Tag {@value #TAG}).
 */
public final class BountyEvent extends ArenaEvent {
    public static final String TAG = "ma_kopfgeld";
    private static final int WARN = 24, MAX = 20 * 60;
    private final UUID target;
    private TextDisplay label;

    public BountyEvent(SlotInstance arena, UUID target) {
        super(arena);
        this.target = target;
        present("kopfgeld", WARN, MAX);
        for (Player p : arena.viewers()) p.playSound(p.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_0, 1f, 1f);
    }

    @Override
    protected boolean step(int t) {
        Player p = org.bukkit.Bukkit.getPlayer(target);
        if (p == null || !arena.fighters().contains(p)) { restore(); return t < WARN; }
        if (t == WARN) {
            p.addScoreboardTag(TAG);
            label = p.getWorld().spawn(p.getLocation().add(0, 2.4, 0), TextDisplay.class, e -> {
                e.setPersistent(false);
                e.setBillboard(Display.Billboard.CENTER);
                e.setShadowed(true);
                e.text(Component.text("♛ KOPFGELD", TextColor.color(0xFFD15C), TextDecoration.BOLD)
                        .append(Component.text(" · 250 Gold", TextColor.color(0xFFE9A8)).decoration(TextDecoration.BOLD, false)));
                e.setTransformation(new Transformation(new Vector3f(0, 0.35f, 0), new AxisAngle4f(), new Vector3f(1.1f, 1.1f, 1.1f), new AxisAngle4f()));
            });
            p.addPassenger(label);
            arena.trackEntity(label);
        }
        if (t >= WARN) {
            if (t % 20 == 0) p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 30, 0, false, false, false));
            if (t % 4 == 0) arena.particle(Particle.DUST, p.getLocation().add(0, 2.1, 0), 3, 0.3, 0.1, 0.3, 0,
                    new Particle.DustOptions(Color.fromRGB(255, 200, 60), 1f));
        }
        return t < MAX && p.getScoreboardTags().contains(TAG) || t < WARN;
    }

    @Override
    public void restore() {
        Player p = org.bukkit.Bukkit.getPlayer(target);
        if (p != null) {
            p.removeScoreboardTag(TAG);
            p.removePotionEffect(PotionEffectType.GLOWING);
        }
        if (label != null && label.isValid()) label.remove();
    }
}
