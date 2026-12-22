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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mutations-Museum im Inselkern der Lobby: jede Mutation als drehendes Symbol mit Namensschild auf einem Sockel,
 * sortiert nach Seltenheit (die seltensten nahe der Mitte). Secret in Glasvitrinen, Verflucht in Käfigen.
 * Jeder Spieler sieht nur die Mutationen aufgedeckt, die er schon einmal im Draft gezogen hat
 * (MutationCollection); alle anderen stehen als dunkle Silhouette mit "???" da.
 * Rechtsklick auf ein Ausstellungsstück zeigt die Beschreibung, sofern freigeschaltet.
 */
public final class Museum {

    public static final String TAG = "mutationsarena_museum";
    public static final String ID_PREFIX = "museum:";

    private final GameManager manager;
    private final List<ItemDisplay> spinners = new ArrayList<>();
    /** Je Mutation: Entities der aufgedeckten Fassung und der Silhouette (pro Spieler ein- oder ausgeblendet). */
    private final Map<String, List<Entity>> shown = new HashMap<>(), hidden = new HashMap<>();
    private int spin;
    private boolean rotating;

    public Museum(GameManager manager) { this.manager = manager; }

    public void spawn() {
        var am = ((de.marc.arena.arena.ArenaManager) manager.arenas());
        List<Location> slots = am.lobbyMarkers(0, "museum_slot");
        if (slots.isEmpty()) return;
        var world = slots.get(0).getWorld();
        for (Entity e : world.getEntities())
            if (e.getScoreboardTags().contains(TAG)) e.remove();
        spinners.clear();
        shown.clear();
        hidden.clear();
        List<Mutation> normal = new ArrayList<>();
        Map<Rarity, List<Mutation>> special = new java.util.EnumMap<>(Rarity.class);
        for (Mutation m : manager.registry().all()) {
            if (m.rarity().special()) special.computeIfAbsent(m.rarity(), k -> new ArrayList<>()).add(m);
            else normal.add(m);
        }
        Comparator<Mutation> byName = Comparator.comparing(Mutation::name);
        normal.sort(Comparator.comparingInt((Mutation m) -> -m.rarity().ordinal()).thenComparing(byName));
        for (List<Mutation> l : special.values()) l.sort(byName);
        for (int li = 0; li < 2; li++) {
            place(normal, am.lobbyMarkers(li, "museum_slot"));
            for (var e : special.entrySet()) place(e.getValue(), am.lobbyMarkers(li, "museum_" + e.getKey().name().toLowerCase(java.util.Locale.ROOT)));
            if (normal.size() > am.lobbyMarkers(li, "museum_slot").size())
                manager.plugin().getLogger().warning("Museum (Lobby " + li + "): " + (normal.size() - am.lobbyMarkers(li, "museum_slot").size()) + " Mutationen ohne Platz.");
        }
        if (!rotating) {
            rotating = true;
            Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::rotate, 20L, 40L);
        }
        for (Player p : Bukkit.getOnlinePlayers()) refresh(p);
    }

    /** Blendet für den Spieler je Mutation die aufgedeckte Fassung oder die Silhouette ein. */
    public void refresh(Player p) {
        var col = manager.collection();
        for (var e : shown.entrySet()) {
            boolean has = col != null && col.has(p.getUniqueId(), e.getKey());
            for (Entity en : e.getValue()) if (en.isValid()) { if (has) p.showEntity(manager.plugin(), en); else p.hideEntity(manager.plugin(), en); }
            for (Entity en : hidden.getOrDefault(e.getKey(), List.of())) if (en.isValid()) { if (has) p.hideEntity(manager.plugin(), en); else p.showEntity(manager.plugin(), en); }
        }
    }

    private void place(List<Mutation> list, List<Location> slots) {
        for (int i = 0; i < list.size() && i < slots.size(); i++) exhibit(list.get(i), slots.get(i));
    }

    private void exhibit(Mutation m, Location at) {
        List<Entity> open = shown.computeIfAbsent(m.id(), k -> new ArrayList<>());
        List<Entity> locked = hidden.computeIfAbsent(m.id(), k -> new ArrayList<>());
        String c = Text.color(m.rarity());
        String kind = m.kind() == MutationKind.ACTIVE ? "aktiv" : "passiv";
        open.add(icon(m, at, 15));
        open.add(label(m, at, c + "<bold>" + m.name() + "</bold>\n" + Text.stars(m.rarity()) + " <dark_gray>· <gray>" + kind));
        locked.add(icon(m, at, 0));
        locked.add(label(m, at, "<dark_gray><bold>???</bold>\n" + c + Text.stars(m.rarity())));
        at.getWorld().spawn(at.clone().add(0, -0.1, 0), Interaction.class, it -> {
            it.setInteractionWidth(0.9f);
            it.setInteractionHeight(1.1f);
            it.setPersistent(false);
            it.addScoreboardTag(TAG);
            it.addScoreboardTag(ID_PREFIX + m.id());
        });
    }

    /** Drehendes Symbol; Helligkeit 0 ergibt eine dunkle Silhouette. */
    private ItemDisplay icon(Mutation m, Location at, int light) {
        boolean special = m.rarity().special();
        float sc = special ? 0.7f : 0.55f;
        ItemDisplay item = at.getWorld().spawn(at.clone().add(0, special ? 0.35 : 0.2, 0), ItemDisplay.class, d -> {
            d.setVisibleByDefault(false);
            d.setItemStack(new ItemStack(m.icon()));
            d.setPersistent(false);
            d.addScoreboardTag(TAG);
            d.setBrightness(new Display.Brightness(light, light));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(sc, sc, sc), new AxisAngle4f()));
            d.setInterpolationDuration(40);
        });
        spinners.add(item);
        return item;
    }

    private TextDisplay label(Mutation m, Location at, String text) {
        boolean special = m.rarity().special();
        return at.getWorld().spawn(at.clone().add(0, special ? 0.95 : 0.78, 0), TextDisplay.class, t -> {
            t.setVisibleByDefault(false);
            t.text(Text.mm(text));
            t.setBillboard(Display.Billboard.CENTER);
            t.setPersistent(false);
            t.addScoreboardTag(TAG);
            t.setShadowed(true);
            t.setBackgroundColor(Color.fromARGB(110, 8, 6, 14));
            t.setViewRange(0.18f);
            float s = special ? 0.55f : 0.45f;
            t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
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
            var col = manager.collection();
            int total = manager.registry().all().size();
            int have = col == null ? 0 : col.count(p.getUniqueId());
            if (col != null && !col.has(p.getUniqueId(), m.id())) {
                p.sendMessage(Text.mm("<dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
                p.sendMessage(Text.mm("<dark_gray><bold>???</bold> <dark_gray>· " + c + Text.stars(m.rarity()) + " " + m.rarity().displayName()));
                p.sendMessage(Text.mm("<gray>Diese Mutation hast du noch nie gezogen. Zieh sie im Draft, dann wird sie hier für dich freigeschaltet."));
                p.sendMessage(Text.mm("<dark_gray>Deine Sammlung: <white>" + have + "<dark_gray>/" + total));
                p.playSound(p.getLocation(), Sound.BLOCK_CHEST_LOCKED, 0.7f, 1.2f);
                return true;
            }
            p.sendMessage(Text.mm("<dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
            p.sendMessage(Text.mm(c + "<bold>" + m.name() + "</bold> <dark_gray>· " + Text.stars(m.rarity()) + " " + c + m.rarity().displayName()
                    + " <dark_gray>· <gray>" + (m.kind() == MutationKind.ACTIVE ? "aktiv, " + m.cooldownSeconds() + " s Abklingzeit" : "passiv")));
            p.sendMessage(Text.mm(m.description()));
            p.sendMessage(Text.mm("<dark_gray>Deine Sammlung: <white>" + have + "<dark_gray>/" + total));
            p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.8f, 1.1f);
            return true;
        }
        return false;
    }
}
