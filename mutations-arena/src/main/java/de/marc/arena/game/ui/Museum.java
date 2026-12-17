package de.marc.arena.game.ui;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Mutations-Museum im Inselkern der Lobby: jede Mutation als drehendes Symbol mit Namensschild auf einem Sockel,
 * sortiert nach Seltenheit (die seltensten nahe der Mitte). Secret in Glasvitrinen, Verflucht in Käfigen.
 * Rechtsklick auf ein Ausstellungsstück zeigt die Beschreibung.
 */
public final class Museum {

    public static final String TAG = "mutationsarena_museum";
    public static final String ID_PREFIX = "museum:";

    private final GameManager manager;
    private final List<ItemDisplay> spinners = new ArrayList<>();
    private int spin;

    public Museum(GameManager manager) { this.manager = manager; }

    public void spawn() {
        List<Location> slots = manager.arenas().lobbyMarkers("museum_slot");
        if (slots.isEmpty()) return;
        var world = slots.get(0).getWorld();
        for (Entity e : world.getNearbyEntities(manager.arenas().lobbySpawn(), 60, 60, 60))
            if (e.getScoreboardTags().contains(TAG)) e.remove();
        List<Mutation> normal = new ArrayList<>(), cursed = new ArrayList<>(), secret = new ArrayList<>();
        for (Mutation m : manager.registry().all()) {
            if (m.rarity() == Rarity.CURSED) cursed.add(m);
            else if (m.rarity() == Rarity.SECRET) secret.add(m);
            else normal.add(m);
        }
        Comparator<Mutation> byName = Comparator.comparing(Mutation::name);
        normal.sort(Comparator.comparingInt((Mutation m) -> -m.rarity().ordinal()).thenComparing(byName));
        cursed.sort(byName);
        secret.sort(byName);
        place(normal, slots);
        place(cursed, manager.arenas().lobbyMarkers("museum_cursed"));
        place(secret, manager.arenas().lobbyMarkers("museum_secret"));
        if (normal.size() > slots.size())
            manager.plugin().getLogger().warning("Museum: " + (normal.size() - slots.size()) + " Mutationen ohne Platz.");
        Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::rotate, 20L, 40L);
    }

    private void place(List<Mutation> list, List<Location> slots) {
        for (int i = 0; i < list.size() && i < slots.size(); i++) exhibit(list.get(i), slots.get(i));
    }

    private void exhibit(Mutation m, Location at) {
        var w = at.getWorld();
        boolean special = m.rarity().special();
        float sc = special ? 0.7f : 0.55f;
        ItemDisplay item = w.spawn(at.clone().add(0, special ? 0.35 : 0.2, 0), ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(m.icon()));
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(sc, sc, sc), new AxisAngle4f()));
            d.setInterpolationDuration(40);
        });
        spinners.add(item);
        String c = Text.color(m.rarity());
        w.spawn(at.clone().add(0, special ? 0.95 : 0.78, 0), TextDisplay.class, t -> {
            t.text(Text.mm(c + "<bold>" + m.name() + "</bold>\n" + Text.stars(m.rarity())
                    + " <dark_gray>· <gray>" + (m.kind() == MutationKind.ACTIVE ? "aktiv" : "passiv")));
            t.setBillboard(Display.Billboard.CENTER);
            t.setPersistent(false);
            t.addScoreboardTag(TAG);
            t.setShadowed(true);
            t.setBackgroundColor(Color.fromARGB(110, 8, 6, 14));
            t.setViewRange(0.18f);
            float s = special ? 0.55f : 0.45f;
            t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
        });
        w.spawn(at.clone().add(0, -0.1, 0), Interaction.class, it -> {
            it.setInteractionWidth(0.9f);
            it.setInteractionHeight(1.1f);
            it.setPersistent(false);
            it.addScoreboardTag(TAG);
            it.addScoreboardTag(ID_PREFIX + m.id());
        });
    }

    private void rotate() {
        spin++;
        float a = (float) (spin * Math.PI / 2);
        for (ItemDisplay d : spinners) {
            if (!d.isValid()) continue;
            Transformation t = d.getTransformation();
            d.setInterpolationDelay(0);
            d.setTransformation(new Transformation(t.getTranslation(), new AxisAngle4f(a, 0, 1, 0), t.getScale(), new AxisAngle4f()));
        }
    }

    /** Rechtsklick auf ein Ausstellungsstück: Beschreibung anzeigen. */
    public static boolean click(GameManager manager, Player p, Entity clicked) {
        for (String tag : clicked.getScoreboardTags()) {
            if (!tag.startsWith(ID_PREFIX)) continue;
            Mutation m = manager.registry().prototype(tag.substring(ID_PREFIX.length()));
            if (m == null) return true;
            String c = Text.color(m.rarity());
            p.sendMessage(Text.mm("<dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
            p.sendMessage(Text.mm(c + "<bold>" + m.name() + "</bold> <dark_gray>· " + Text.stars(m.rarity()) + " " + c + m.rarity().displayName()
                    + " <dark_gray>· <gray>" + (m.kind() == MutationKind.ACTIVE ? "aktiv, " + m.cooldownSeconds() + " s Abklingzeit" : "passiv")));
            p.sendMessage(Text.mm(m.description()));
            p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.1f);
            return true;
        }
        return false;
    }
}
