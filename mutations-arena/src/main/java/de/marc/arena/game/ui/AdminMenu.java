package de.marc.arena.game.ui;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaMode;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.AdminSettings;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.combat.StatApplier;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Side;
import de.marc.arena.game.mutation.AbilityService;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Admin-Werkzeuge für Tests (im Match, im Solo-Training und im Testmodus). */
public final class AdminMenu extends Menu {

    private enum View { MAIN, GIVE_RARITY, DRAFT_RARITY, SIDES, ARENAS }

    private final GameManager manager;
    private View view = View.MAIN;

    public AdminMenu(Player viewer, GameManager manager) {
        super(viewer, 6, Text.mm("<dark_red><bold>Admin</bold> <dark_gray>· MutationsArena"));
        this.manager = manager;
    }

    private Match match() { return manager.match(); }

    @Override
    public void render() {
        inventory.clear();
        for (int s = 0; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
        switch (view) {
            case MAIN -> renderMain();
            case GIVE_RARITY -> renderRarity("<light_purple>Zufällige Mutation geben", false);
            case DRAFT_RARITY -> renderRarity("<gold>Draft erzwingen", true);
            case SIDES -> renderSides();
            case ARENAS -> renderArenas();
        }
        if (view != View.MAIN) inventory.setItem(45, Items.of(Material.ARROW).name("<yellow>« Zurück").build());
        inventory.setItem(49, Items.of(Material.BARRIER).name("<red>Schließen").build());
    }

    private static String toggle(boolean on) { return on ? "<green><bold>AN" : "<red><bold>AUS"; }

    private void renderMain() {
        AdminSettings a = manager.admin();
        Match m = match();
        String status = m == null ? "<gray>Kein Match" : m.isSandbox() ? "<white>Testmodus" : (m.isTraining() ? "<aqua>Solo-Training" : "<green>Match")
                + " <dark_gray>· <gray>Runde " + m.round() + " · " + m.phase().displayName();
        inventory.setItem(4, Items.of(Material.COMMAND_BLOCK).name("<dark_red><bold>Admin-Werkzeuge").lore(status)
                .lore("<dark_gray>Shift-Klick wirkt bei Gold/Heilen/Draft auf alle").build());

        inventory.setItem(10, Items.of(Material.GOLD_NUGGET).name("<gold>+500 Gold").lore("<gray>Shift: an alle").build());
        inventory.setItem(11, Items.of(Material.GOLD_BLOCK).name("<gold><bold>+5000 Gold").lore("<gray>Shift: an alle").build());
        inventory.setItem(12, Items.of(Material.GOLDEN_APPLE).name("<green>Voll heilen").lore("<gray>Shift: alle").build());
        inventory.setItem(13, Items.of(Material.CLOCK).name("<aqua>Abklingzeiten zurücksetzen").build());
        inventory.setItem(14, Items.of(Material.REPEATER).name("<aqua>Keine Abklingzeiten: " + toggle(a.noCooldown(viewer.getUniqueId())))
                .glow(a.noCooldown(viewer.getUniqueId())).build());
        inventory.setItem(15, Items.of(Material.TOTEM_OF_UNDYING).name("<yellow>Unverwundbar: " + toggle(a.god(viewer.getUniqueId())))
                .lore("<gray>Kein Schaden, Sturz ins Nichts → zurück in die Arena").glow(a.god(viewer.getUniqueId())).build());
        inventory.setItem(16, Items.of(Material.BLAZE_POWDER).name("<red>Feuerring pausieren: " + toggle(a.ringPaused()))
                .lore("<gray>Ring-Schaden wird im Kern ignoriert.")
                .lore("<dark_gray>Die sichtbare Wand schrumpft weiter (API bietet kein Pausieren).")
                .glow(a.ringPaused()).build());

        inventory.setItem(19, Items.of(Material.KNOWLEDGE_BOOK).name("<aqua>Mutations-Katalog").lore("<gray>Shift-Klick auf eine Karte gibt sie dir").build());
        inventory.setItem(20, Items.of(Material.AMETHYST_SHARD).name("<light_purple>Zufällige Mutation geben").lore("<gray>Seltenheit wählen …").build());
        inventory.setItem(21, Items.of(Material.NETHER_STAR).name("<gold>Draft jetzt erzwingen").lore("<gray>z. B. drei mythische Karten").glow(true).build());
        inventory.setItem(17, Items.of(Material.ENDER_EYE).name("<gradient:#35F2FF:#FF3EC8:#FFE9A8><bold>Karte ziehen (mit Animation)</bold></gradient>")
                .lore("<gray>Jede Karte einzeln auswählen und ihre Aufdeck-Animation ansehen").glow(true).build());
        inventory.setItem(22, Items.of(Material.LAVA_BUCKET).name("<red>Alle eigenen Mutationen entfernen").build());
        inventory.setItem(23, Items.of(Material.FEATHER).name("<yellow>Phase überspringen").build());
        inventory.setItem(24, Items.of(Material.COMPARATOR).name("<yellow>Runde: <white>" + (m == null ? "–" : m.round()))
                .lore("<gray>Linksklick +1, Rechtsklick −1").build());
        inventory.setItem(25, Items.of(Material.RED_DYE).name("<red>Leben einer Seite setzen").lore("<gray>Seite wählen …").build());

        inventory.setItem(27, Items.of(Material.ZOMBIE_HEAD).name("<gray><bold>Trainingsgegner").lore("<gray>Erscheinen dort, wo du hinschaust.")
                .lore("<dark_gray>Ohne Match startet der Testmodus.").build());
        inventory.setItem(28, Items.of(Material.LEATHER_CHESTPLATE).name("<white>Schlagpuppe I <gray>(Leder)").lore("<gray>Steht still, zeigt DPS, setzt sich zurück").hideAll().build());
        inventory.setItem(29, Items.of(Material.IRON_CHESTPLATE).name("<white>Schlagpuppe II <gray>(Eisen)").hideAll().build());
        inventory.setItem(30, Items.of(Material.NETHERITE_CHESTPLATE).name("<white>Schlagpuppe III <gray>(Netherit)").hideAll().build());
        inventory.setItem(31, Items.of(Material.WOODEN_SWORD).name("<red>Kämpfer I <gray>(Leder)").lore("<gray>Greift dich an (Nahkampf oder Bogen)").hideAll().build());
        inventory.setItem(32, Items.of(Material.IRON_SWORD).name("<red>Kämpfer II <gray>(Eisen)").hideAll().build());
        inventory.setItem(33, Items.of(Material.NETHERITE_SWORD).name("<red>Kämpfer III <gray>(Netherit)").hideAll().build());
        int bots = m == null ? 0 : m.training().all().size();
        inventory.setItem(34, Items.of(Material.STRUCTURE_VOID).name("<red>Alle Trainingsgegner entfernen").lore("<gray>Aktuell: <white>" + bots).build());

        String forced = a.forcedArena();
        ArenaInfo fa = forced == null || !manager.worldReady() ? null : manager.arenas().byId(forced);
        inventory.setItem(38, Items.of(Material.IRON_HELMET).name("<aqua>Solo-Training starten")
                .lore("<white>Linksklick <gray>– 2v2 (du gegen Trainingsgegner)")
                .lore("<white>Rechtsklick <gray>– Jeder gegen jeden (3 Seiten)")
                .lore("<white>Shift-Klick <gray>– 2v2 mit allen Online-Spielern als Team").hideAll().build());
        inventory.setItem(40, Items.of(Material.FILLED_MAP).name("<green>Nächste Arena festlegen")
                .lore("<gray>Festgelegt: <white>" + (fa == null ? "– (Rotation)" : fa.displayName())).hideAll().build());
        inventory.setItem(42, Items.of(Material.RED_CONCRETE).name("<red>Match / Testmodus stoppen").build());
    }

    /** Sechs normale Stufen in Reihe 3, Sonderziehungen darunter. */
    private static int raritySlot(int i) { return i < 6 ? 19 + i : 28 + i - 6; }

    private static Rarity rarityAt(int slot) {
        for (int i = 0; i < Rarity.values().length; i++) if (raritySlot(i) == slot) return Rarity.values()[i];
        return null;
    }

    private void renderRarity(String title, boolean draft) {
        inventory.setItem(4, Items.of(draft ? Material.NETHER_STAR : Material.AMETHYST_SHARD).name(title)
                .lore(draft ? "<gray>Shift-Klick: für alle Spieler im Match" : "<gray>Eine zufällige, noch nicht besessene").build());
        Rarity[] rs = Rarity.values();
        for (int i = 0; i < rs.length; i++) {
            Rarity r = rs[i];
            inventory.setItem(raritySlot(i), Items.of(r.frame()).name(Text.color(r) + "<bold>" + r.displayName())
                    .lore(Text.stars(r)).lore("<gray>" + manager.registry().byRarity(r).size() + " Mutationen").build());
        }
        if (draft) inventory.setItem(40, Items.of(Material.BOOK).name("<white>Normaler Draft <gray>(Tabelle)").build());
    }

    private void renderSides() {
        Match m = match();
        inventory.setItem(4, Items.of(Material.RED_DYE).name("<red>Leben setzen").lore("<gray>Links +1 · Rechts −1 · Shift ±5").build());
        if (m == null || m.isSandbox()) {
            inventory.setItem(22, Items.of(Material.GRAY_DYE).name("<gray>Kein Match aktiv").build());
            return;
        }
        int slot = 19;
        for (Side s : m.sides()) {
            if (slot > 25) break;
            inventory.setItem(slot++, Items.of(s.color().wool).name(s.displayName() + " <white>" + s.lives() + "<red>❤")
                    .lore(s.eliminated() ? "<dark_gray>ausgeschieden" : "<gray>im Spiel").build());
        }
    }

    /** Normale Arenen ab der zweiten Reihe, darunter alle Special-Arenen. */
    private Map<Integer, ArenaInfo> arenaSlots() {
        Map<Integer, ArenaInfo> out = new LinkedHashMap<>();
        int i = 0;
        for (ArenaInfo a : manager.arenas().arenas()) { if (i >= 27) break; out.put(9 + i++, a); }
        List<ArenaInfo> specials = manager.arenas().specials();
        int size = specials.size(), extra = Math.max(0, size - 9);
        // neun füllen die fünfte Reihe; was darüber hinausgeht, steht rechtsbündig in der vierten neben den letzten normalen
        for (int n = 0; n < size; n++) {
            int slot = n < 9 ? 36 + (9 - Math.min(9, size)) / 2 + n : 36 - extra + n - 9;
            if (out.putIfAbsent(slot, specials.get(n)) != null) manager.plugin().getLogger().warning("Admin-Menü: kein Platz für " + specials.get(n).id());
        }
        return out;
    }

    private void renderArenas() {
        inventory.setItem(4, Items.of(Material.FILLED_MAP).name("<green>Nächste Arena").lore("<gray>Gilt einmal für die nächste Vorbereitung").hideAll().build());
        if (!manager.worldReady()) return;
        String forced = manager.admin().forcedArena();
        for (var e : arenaSlots().entrySet()) {
            ArenaInfo a = e.getValue();
            boolean sel = a.id().equals(forced);
            var it = Items.of(a.icon() == null ? Material.GRASS_BLOCK : a.icon())
                    .name((sel ? "<green><bold>» " : a.special() ? "<gradient:#FFE07A:#FF9E2C><bold>★ " : "<white>") + a.displayName()).lore("<gray>" + a.description());
            if (a.special()) it.lore("<gold>Special-Arena <gray>mit eigenem Intro").lore("<white>Linksklick <gray>– als nächste Arena spielen").lore("<white>Rechtsklick <gray>– Intro jetzt ansehen");
            inventory.setItem(e.getKey(), it.lore("<dark_gray>" + a.id()).glow(sel || a.special()).hideAll().build());
        }
        inventory.setItem(53, Items.of(Material.HOPPER).name("<yellow>Keine Festlegung (Zufall)").glow(forced == null).build());
    }

    // ------------------------------------------------------------------ Klicks

    @Override
    public void click(int slot, ClickType type) {
        if (slot == 49) { viewer.closeInventory(); return; }
        if (slot == 45 && view != View.MAIN) { view = View.MAIN; render(); return; }
        switch (view) {
            case MAIN -> clickMain(slot, type);
            case GIVE_RARITY -> { Rarity r = rarityAt(slot); if (r != null) giveRandom(r); }
            case DRAFT_RARITY -> {
                Rarity r = rarityAt(slot);
                if (r != null) forceDraft(r, type.isShiftClick());
                else if (slot == 40) forceDraft(null, type.isShiftClick());
            }
            case SIDES -> clickSides(slot, type);
            case ARENAS -> clickArenas(slot, type);
        }
        if (viewer.isOnline() && isOpen()) render();
    }

    private void clickMain(int slot, ClickType type) {
        AdminSettings a = manager.admin();
        boolean all = type.isShiftClick();
        switch (slot) {
            case 10, 11 -> gold(slot == 10 ? 500 : 5000, all);
            case 12 -> heal(all);
            case 13 -> {
                ArenaPlayer ap = self(false);
                if (ap != null) { match().abilities().reset(ap, viewer, null); ok("Abklingzeiten zurückgesetzt."); }
            }
            case 14 -> ok("Keine Abklingzeiten: " + toggle(a.toggleNoCooldown(viewer.getUniqueId())));
            case 15 -> ok("Unverwundbar: " + toggle(a.toggleGod(viewer.getUniqueId())));
            case 16 -> ok("Feuerring pausiert: " + toggle(a.toggleRingPaused()) + " <dark_gray>(Ring-Schaden wird im Kern ignoriert)");
            case 19 -> new CatalogMenu(viewer, manager).open();
            case 17 -> CatalogMenu.openDraw(viewer, manager);
            case 20 -> view = View.GIVE_RARITY;
            case 21 -> view = View.DRAFT_RARITY;
            case 22 -> removeMutations();
            case 23 -> {
                if (match() == null) { fail("Kein Match aktiv."); return; }
                ok(match().skip());
            }
            case 24 -> {
                Match m = match();
                if (m == null || m.isSandbox()) { fail("Nur in einem Match."); return; }
                m.setRound(m.round() + (type.isRightClick() ? -1 : 1));
                ok("Runde ist jetzt <white>" + m.round() + "<gray> (wirkt auf Draft-Plan, Lebensverlust, Gegnerstärke).");
            }
            case 25 -> view = View.SIDES;
            case 28, 29, 30 -> spawnBot(true, slot - 27);
            case 31, 32, 33 -> spawnBot(false, slot - 30);
            case 34 -> {
                Match m = match();
                ok((m == null ? 0 : m.training().clearAll()) + " Trainingsgegner entfernt.");
            }
            case 38 -> {
                viewer.closeInventory();
                manager.startSolo(viewer, type.isRightClick() && !type.isShiftClick() ? ArenaMode.FFA : ArenaMode.DUO, type.isShiftClick());
            }
            case 40 -> view = View.ARENAS;
            case 42 -> {
                if (match() == null) { fail("Es läuft nichts."); return; }
                manager.stopMatch(viewer);
            }
            default -> {}
        }
    }

    private void clickSides(int slot, ClickType type) {
        Match m = match();
        if (m == null || m.isSandbox() || slot < 19 || slot > 25) return;
        int idx = slot - 19;
        if (idx >= m.sides().size()) return;
        Side s = m.sides().get(idx);
        int delta = (type.isShiftClick() ? 5 : 1) * (type.isRightClick() ? -1 : 1);
        s.setLives(s.lives() + delta);
        ok(s.displayName() + " <gray>hat jetzt <white>" + s.lives() + "<red>❤" + (s.eliminated() ? " <dark_gray>(ausgeschieden ab Rundenende)" : ""));
    }

    private void clickArenas(int slot, ClickType type) {
        if (!manager.worldReady()) return;
        if (slot == 53) { manager.admin().setForcedArena(null); ok("Nächste Arena: wieder Zufall."); return; }
        ArenaInfo a = arenaSlots().get(slot);
        if (a == null) return;
        if (a.special() && type.isRightClick()) {
            viewer.closeInventory();
            IntroPreview.play(manager, viewer, a);
            return;
        }
        manager.admin().setForcedArena(a.id());
        ok("Nächste Arena: <white>" + a.displayName());
    }

    // ------------------------------------------------------------------ Aktionen

    /** Eigener ArenaPlayer; erzeugt bei Bedarf Testmodus + Teilnahme. */
    private ArenaPlayer self(boolean create) {
        Match m = create ? manager.ensureMatchOrSandbox(viewer) : match();
        if (m == null) { fail("Kein Match aktiv."); return null; }
        ArenaPlayer ap = m.player(viewer);
        if (ap == null && m.isSandbox()) ap = m.addSandboxPlayer(viewer);
        if (ap == null) fail("Du spielst in diesem Match nicht mit.");
        return ap;
    }

    private void gold(int amount, boolean all) {
        Match m = match();
        if (m == null) { fail("Kein Match aktiv."); return; }
        List<ArenaPlayer> targets = new ArrayList<>();
        if (all) targets.addAll(m.players());
        else { ArenaPlayer ap = self(false); if (ap != null) targets.add(ap); }
        for (ArenaPlayer ap : targets) ap.setGold(ap.gold() + amount);
        if (!targets.isEmpty()) ok("+" + amount + " Gold an " + (all ? "alle" : "dich") + ".");
    }

    private void heal(boolean all) {
        Match m = match();
        List<Player> targets = new ArrayList<>();
        if (all && m != null) for (ArenaPlayer ap : m.players()) { Player p = ap.player(); if (p != null) targets.add(p); }
        else targets.add(viewer);
        for (Player p : targets) {
            p.setHealth(StatApplier.maxHealth(p));
            p.setFireTicks(0);
            p.setFoodLevel(20);
        }
        ok("Geheilt" + (all ? " (alle)." : "."));
    }

    private void removeMutations() {
        ArenaPlayer ap = self(false);
        if (ap == null) return;
        int n = ap.mutations().size();
        Match m = match();
        m.hooks().removeAll(ap);
        ap.cooldowns().clear();
        for (int i = 0; i < viewer.getInventory().getSize(); i++) {
            if (AbilityService.isAbilityItem(viewer.getInventory().getItem(i))) viewer.getInventory().setItem(i, null);
        }
        StatApplier.clearPluginModifiers(viewer);
        de.marc.arena.game.combat.OldPvp.enable(viewer, manager.config().attackSpeed, manager.config().noDamageTicks);
        m.context().refreshStats(viewer);
        ok(n + " Mutationen entfernt.");
    }

    private void giveRandom(Rarity r) {
        ArenaPlayer ap = self(true);
        if (ap == null) return;
        Match m = match();
        Mutation pick = manager.registry().roll(r, m.mode(), new HashSet<>(ap.mutationIds()), m.random());
        if (pick == null) { fail("Keine freie " + r.displayName() + "-Mutation mehr."); return; }
        manager.giveMutation(viewer, viewer, pick.id());
    }

    private void forceDraft(Rarity r, boolean all) {
        Match m = all ? match() : manager.ensureMatchOrSandbox(viewer);
        if (m == null) { fail("Kein Match aktiv."); return; }
        List<ArenaPlayer> targets = new ArrayList<>();
        if (all) targets.addAll(m.players());
        else { ArenaPlayer ap = self(true); if (ap != null) targets.add(ap); }
        int done = 0;
        for (ArenaPlayer ap : targets) {
            Player p = ap.player();
            if (p != null && p != viewer) { if (m.draft().force(ap, p, r)) done++; }
        }
        ok("Draft erzwungen" + (r == null ? "" : " (" + Text.color(r) + r.displayName() + "<gray>)") + (all ? " für " + (done + 1) + " Spieler." : "."));
        ArenaPlayer me = m.player(viewer);
        if (me != null && targets.contains(me)) {
            viewer.closeInventory();
            if (!m.draft().force(me, viewer, r)) fail("Keine passenden Karten.");
        }
    }

    private void spawnBot(boolean dummy, int tier) {
        Match m = manager.ensureMatchOrSandbox(viewer);
        if (m == null) return;
        if (!manager.inArenaWorld(viewer)) { fail("Nur in der Arena-Welt."); return; }
        if (manager.inLobby(viewer.getLocation())) { fail("Nicht in der Lobby – dort ist kein Kampf möglich. Geh z. B. per /arena build in eine Arena."); return; }
        if (m.isSandbox() && m.player(viewer) == null) m.addSandboxPlayer(viewer);
        Location loc;
        Block target = viewer.getTargetBlockExact(20);
        if (target != null) loc = target.getLocation().add(0.5, 1, 0.5);
        else loc = viewer.getLocation().add(viewer.getLocation().getDirection().setY(0).normalize().multiply(3));
        loc.setYaw(viewer.getLocation().getYaw() + 180);
        if (m.training().spawnFree(loc, dummy, tier) != null) ok((dummy ? "Schlagpuppe " : "Kämpfer ") + "Stufe " + tier + " erschienen.");
        else fail("Konnte nicht erscheinen.");
    }

    private void ok(String msg) {
        viewer.sendMessage(Text.msg("<green>✔ <gray>" + msg));
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.5f);
    }

    private void fail(String msg) {
        viewer.sendMessage(Text.msg("<red>✘ " + msg));
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
    }
}
