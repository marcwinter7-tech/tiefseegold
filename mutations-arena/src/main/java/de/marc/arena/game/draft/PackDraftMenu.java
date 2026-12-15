package de.marc.arena.game.draft;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.pack.GlyphString;
import de.marc.arena.game.pack.Glyphs;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.ui.Menu;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draft in der Pack-Optik (Variante A „Kartentisch“, docs/design/DRAFT-DESIGN.md):
 * Hintergrund, Karten, Strahlen und Timer sind Bild-Glyphen im Menütitel, animiert über
 * {@code InventoryView#setTitle(String)} ohne Neuöffnen. Klickflächen sind unsichtbare Items mit Tooltip.
 * Karte k belegt die Spalten 3k..3k+2 in den Reihen 0..4, Reihe 5 ist die Leiste.
 */
public final class PackDraftMenu extends Menu implements DraftView {

    private static final int[] QUAKE = {-3, 2, -2, 3, -1, 1};
    private static final String[] ANIM = {"_a", "_b", "_c", "_d"};
    private static final int BACK = 0, CHARGE = 1, OPEN = 2;

    private record Step(int at, Runnable action) {}

    private final ArenaPlayer ap;
    private final DraftService draft;
    private final Match match;
    private final Glyphs g;

    private final List<Step> steps = new ArrayList<>();
    private final int[] phase = new int[3];
    private final int[] burstUntil = new int[3];
    private final int[] chargeFrom = new int[3];
    private List<String> shownIds = List.of();
    private boolean quake, mythIntro, ready;
    private int picked = -1;
    private int age;
    private int lastTickSecond = -1;
    private String lastTitle;
    private BukkitTask task;

    public PackDraftMenu(Player viewer, ArenaPlayer ap, DraftService draft, Match match) {
        super(viewer, 6, PackItems.title("§f"));
        this.ap = ap;
        this.draft = draft;
        this.match = match;
        this.g = PackService.glyphs();
    }

    /** Öffnet mit gleich passendem Titel (Rückseiten bzw. bereits aufgedeckte Karten). */
    @Override
    public void open() {
        setupTimeline();
        render();
        viewer.openInventory(inventory);
        lastTitle = null;
        pushTitle();
        task = Bukkit.getScheduler().runTaskTimer(match.plugin(), this::tick, 1L, 1L);
    }

    // ------------------------------------------------------------------ Ablauf

    private List<Mutation> cards() {
        DraftOffer o = ap.draft();
        return o == null ? List.of() : o.cards();
    }

    private static List<String> ids(List<Mutation> cards) {
        List<String> l = new ArrayList<>();
        for (Mutation m : cards) l.add(m.id());
        return l;
    }

    /** Aufdeck-Ablauf wie im Prototyp (Zeiten in ms → Ticks): seltenste zuletzt, ab Episch Aufladen. */
    private void setupTimeline() {
        steps.clear();
        age = 0;
        picked = -1;
        quake = mythIntro = false;
        List<Mutation> cards = cards();
        shownIds = ids(cards);
        DraftOffer offer = ap.draft();
        for (int k = 0; k < 3; k++) { phase[k] = BACK; burstUntil[k] = -1; }
        if (offer != null && offer.revealed()) {
            for (int k = 0; k < 3; k++) phase[k] = OPEN;
            ready = true;
            return;
        }
        ready = false;
        List<Integer> order = new ArrayList<>();
        for (int k = 0; k < cards.size() && k < 3; k++) order.add(k);
        order.sort(Comparator.comparingInt(k -> cards.get(k).rarity().ordinal()));
        int t = 10; // 500 ms
        for (int pos : order) {
            int tier = cards.get(pos).rarity().ordinal();
            if (tier >= 3) {
                final int ct = t;
                at(t, () -> {
                    phase[pos] = CHARGE;
                    chargeFrom[pos] = ct;
                    sfx("draft.charge." + tier, 1f);
                });
                if (tier == 5) {
                    at(t + 6, () -> quake = true);
                    at(t + 18, () -> { mythIntro = true; sfx("draft.thunder", 1f); });
                    t += 42;
                    at(t, () -> { quake = false; mythIntro = false; });
                } else {
                    t += tier == 4 ? 22 : 14;
                }
            }
            final int ot = t;
            at(t, () -> {
                phase[pos] = OPEN;
                if (tier >= 2) burstUntil[pos] = ot + 19;
                sfx("draft.flip", 1f);
                sfx("draft.reveal." + tier, 1f);
                render();
            });
            t += 10; // 520 ms
        }
        at(t, () -> {
            ready = true;
            DraftOffer o = ap.draft();
            if (o != null) o.setRevealed(true);
            render();
        });
    }

    private void at(int tick, Runnable r) { steps.add(new Step(tick, r)); }

    private void tick() {
        if (!isOpen()) { cancel(); return; }
        age++;
        for (Step s : new ArrayList<>(steps)) {
            if (s.at() <= age) {
                steps.remove(s);
                s.action().run();
            }
        }
        // Ticken in den letzten 10 Sekunden
        if (picked < 0 && match.phase() == Phase.PREPARATION) {
            int secs = match.phaseSecondsLeft();
            if (secs != lastTickSecond) {
                lastTickSecond = secs;
                if (secs <= 10 && secs > 0) sfx("draft.tick", 0.8f);
                renderBar();
            }
        }
        boolean animating = quake || mythIntro || !steps.isEmpty();
        if (animating || age % 2 == 0) pushTitle();
    }

    private void cancel() {
        if (task != null) { task.cancel(); task = null; }
    }

    @Override
    public void onClose() { cancel(); }

    private void sfx(String key, float volume) { PackService.sound(viewer, key, volume, 1f); }

    // ------------------------------------------------------------------ Titel (Glyphen)

    private int cardX(int k) { return g.layoutListInt("card_x", k, 7 + k * 54); }

    private int cardW() { return g.layoutInt("card_w", 54); }

    private int cardCx(int k) { return cardX(k) + cardW() / 2; }

    /** Animierte Variante (Name_a … _d), sonst der Grundname. */
    private String anim(String base, int speed) {
        String a = base + ANIM[(age / speed) % 4];
        return g.has(a) ? a : base;
    }

    private void centered(GlyphString t, String name, int cx, String dxKey) {
        if (name == null || !g.has(name)) return;
        int dx = g.layoutInt(dxKey, Integer.MIN_VALUE);
        if (dx != Integer.MIN_VALUE) t.glyph(name, cx - cardW() / 2 + dx);
        else t.glyphCentered(name, cx);
    }

    private String buildTitle() {
        GlyphString t = GlyphString.menuTitle(g);
        int qx = quake ? QUAKE[age % QUAKE.length] : 0;
        List<Mutation> cards = cards();
        DraftOffer offer = ap.draft();

        t.glyph("draft_bg", g.layoutInt("draft_bg_x", 0) + qx);

        // Lichtstrahlen hinter allen Karten (Legendär/Mythisch offen)
        int rk = raysCard(cards);
        if (rk >= 0) {
            int tier = cards.get(rk).rarity().ordinal();
            String rays = anim("rays_" + tier, 3);
            int rx = g.layoutListInt("rays_x", rk, Integer.MIN_VALUE);
            if (rx != Integer.MIN_VALUE) t.glyph(rays, rx + qx);
            else t.glyphCentered(rays, cardCx(rk) + qx);
        }

        // Kopfzeile (optional, wenn das Pack eine Zeile dafür hat)
        if (g.line("draft_title") != null && offer != null) {
            t.textCentered("draft_title", "DRAFT " + offer.number() + " / " + match.config().draftRounds.size(),
                    g.layoutInt("draft_title_x", 88) + qx);
        }

        for (int k = 0; k < 3 && k < cards.size(); k++) {
            Mutation m = cards.get(k);
            int tier = m.rarity().ordinal();
            int x = cardX(k) + qx;
            int cx = x + cardW() / 2;
            if (phase[k] != OPEN) {
                String back = "card_back";
                int jitter = 0;
                if (phase[k] == CHARGE) {
                    back = g.first("card_back_charge_" + tier, "card_back");
                    jitter = ((age - chargeFrom[k]) % 2 == 0) ? 1 : -1;
                    if (tier == 5) jitter *= 2;
                }
                t.glyph(back, x + g.layoutInt("card_back_dx", 0) + jitter);
                continue;
            }
            String frame = tier >= 4 ? anim("card_frame_" + tier, 3) : "card_frame_" + tier;
            t.glyph(frame, x + g.layoutInt("card_frame_dx", 0));
            centered(t, m.kind() == MutationKind.ACTIVE ? "badge_active" : "badge_passive", cx, "badge_dx");
            centered(t, "pips_" + m.rarity().tier(), cx, "pips_dx");
            cardName(t, m, cx);
            if (burstUntil[k] >= age && tier >= 2) centered(t, "card_burst_" + tier, cx, "card_burst_dx");
            if (picked >= 0) {
                if (picked == k) t.glyph("card_selected", x + g.layoutInt("card_selected_dx", 0));
                else t.glyph("card_dim", x + g.layoutInt("card_dim_dx", 0));
            }
        }

        // Leiste: Timer + Reroll
        t.glyph("timer_" + timerStage(), g.layoutInt("timer_x", 61) + qx);
        t.glyph(canReroll() ? "reroll_on" : "reroll_off", g.layoutInt("reroll_x", 7) + qx);

        // Mythisch: Vignette flackert, Banner knallt
        if (mythIntro) {
            if ((age / 2) % 2 == 0) t.glyph("myth_flash", g.layoutInt("myth_flash_x", 0));
            int bx = g.layoutInt("myth_banner_x", Integer.MIN_VALUE);
            if (bx != Integer.MIN_VALUE) t.glyph("myth_banner", bx + qx);
            else t.glyphCentered("myth_banner", 88 + qx);
        }
        return t.build();
    }

    private void cardName(GlyphString t, Mutation m, int cx) {
        Glyphs.Line line = g.line("card_name");
        if (line == null) return;
        String name = m.name().toUpperCase(java.util.Locale.GERMANY);
        int max = g.layoutInt("card_name_max", cardW() - 4);
        String color = PackItems.legacy(m.rarity());
        if (line.width(name) > max && g.line("card_name_2") != null && name.contains(" ")) {
            // auf zwei Zeilen verteilen (am Leerzeichen nahe der Mitte)
            int best = -1;
            for (int i = 0; i < name.length(); i++) {
                if (name.charAt(i) == ' ' && (best < 0 || Math.abs(i - name.length() / 2) < Math.abs(best - name.length() / 2))) best = i;
            }
            String a = fit(line, name.substring(0, best), max);
            String b = fit(g.line("card_name_2"), name.substring(best + 1), max);
            t.color(color);
            t.textCentered("card_name", a, cx + g.layoutInt("card_name_dx", 0));
            t.textCentered("card_name_2", b, cx + g.layoutInt("card_name_dx", 0));
            t.white();
            return;
        }
        t.color(color);
        t.textCentered("card_name", fit(line, name, max), cx + g.layoutInt("card_name_dx", 0));
        t.white();
    }

    private static String fit(Glyphs.Line line, String text, int max) {
        if (line.width(text) <= max) return text;
        String s = text;
        while (s.length() > 1 && line.width(s + ".") > max) s = s.substring(0, s.length() - 1);
        return s.trim() + ".";
    }

    private int raysCard(List<Mutation> cards) {
        int best = -1;
        for (int k = 0; k < 3 && k < cards.size(); k++) {
            int tier = cards.get(k).rarity().ordinal();
            if (tier < 4 || phase[k] != OPEN) continue;
            if (picked >= 0 && picked != k) continue;
            if (best < 0 || tier > cards.get(best).rarity().ordinal()) best = k;
        }
        return best;
    }

    private int timerStage() {
        if (match.phase() != Phase.PREPARATION) return 20;
        return Math.max(0, Math.min(20, Math.round(match.phaseProgress() * 20f)));
    }

    private boolean canReroll() {
        DraftOffer o = ap.draft();
        return o != null && !o.chosen() && ready && picked < 0 && (o.freeRerolls() > 0 || ap.rerollTokens() > 0);
    }

    private void pushTitle() {
        if (!isOpen()) return;
        String title = buildTitle();
        if (title.equals(lastTitle)) return;
        lastTitle = title;
        try {
            viewer.getOpenInventory().setTitle(title);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Items (Klickflächen + Tooltips)

    @Override
    public void render() {
        inventory.clear();
        List<Mutation> cards = cards();
        for (int k = 0; k < 3; k++) {
            int col = k * 3;
            if (k >= cards.size()) continue;
            Mutation m = cards.get(k);
            ItemStack face;
            if (phase[k] != OPEN) {
                face = PackItems.leer(Text.name("<gray>Karte wird aufgedeckt …"), List.of(), null);
            } else {
                face = PackItems.leer(Text.name(CardRenderer.title(m)), lore(m, k), PackItems.rarityStyle(m.rarity()));
            }
            for (int row = 0; row < 5; row++) for (int c = 0; c < 3; c++) inventory.setItem(row * 9 + col + c, face);
            if (phase[k] == OPEN) {
                ItemStack icon = Items.of(m.icon()).name(CardRenderer.title(m)).lore(lore(m, k))
                        .glow(m.rarity().ordinal() >= Rarity.EPIC.ordinal()).hideAll().build();
                inventory.setItem(9 + col + 1, PackItems.styled(icon, PackItems.rarityStyle(m.rarity())));
            }
        }
        renderBar();
    }

    private List<Component> lore(Mutation m, int k) {
        List<Component> l = new ArrayList<>();
        Rarity r = m.rarity();
        l.add(Text.lore(Text.stars(r) + "  " + Text.color(r) + "<bold>" + r.displayName().toUpperCase(java.util.Locale.GERMANY)));
        if (m.kind() == MutationKind.ACTIVE) {
            l.add(Text.lore("<#F4F1FA><bold>⚡ AKTIV</bold> <dark_gray>· <gray>⌚ Abklingzeit <white><bold>" + m.cooldownSeconds() + " s"));
        } else {
            l.add(Text.lore("<#C9C2DC>∞ PASSIV <dark_gray>· <gray>wirkt immer"));
        }
        l.add(Component.empty());
        l.addAll(Text.wrap(PackItems.highlightNumbers(m.description()), 34, NamedTextColor.GRAY));
        if (m.requiresAlly()) l.add(Text.lore("<light_purple>Team-Mutation"));
        if (m.kind() == MutationKind.ACTIVE) l.add(Text.lore("<dark_gray>Fähigkeits-Item in der Hotbar (Rechtsklick)"));
        l.add(Component.empty());
        if (picked == k) l.add(Text.lore("<green><bold>✔ GEWÄHLT"));
        else if (picked >= 0) l.add(Text.lore("<dark_gray>Nicht gewählt"));
        else if (!ready) l.add(Text.lore("<gray>Karten werden aufgedeckt …"));
        else l.add(Text.lore(Text.color(r) + "<bold>» WÄHLEN «</bold> <gray>(Klick)"));
        return l;
    }

    private void renderBar() {
        DraftOffer offer = ap.draft();
        if (offer == null) return;
        // Reroll (Spalten 0–2)
        boolean free = offer.freeRerolls() > 0;
        List<Component> rl = new ArrayList<>();
        rl.add(Text.lore(free ? "<green>1 freier Reroll verfügbar" : "<gray>Freier Reroll verbraucht"));
        rl.add(Text.lore("<gray>Reroll-Tokens: <white>" + ap.rerollTokens() + " <dark_gray>(Shop, " + match.config().rerollTokenPrice + " Gold)"));
        rl.add(Text.lore(canReroll() ? "<aqua>Klick: drei neue Karten" : !ready ? "<gray>Warte, bis alle Karten offen sind" : "<red>Kein Reroll mehr"));
        ItemStack reroll = PackItems.leer(Text.name(canReroll() ? "<aqua><bold>Neu würfeln" : "<gray>Neu würfeln"), rl, null);
        for (int s = 45; s <= 47; s++) inventory.setItem(s, reroll);
        // Timer (Spalten 3–5)
        List<Component> tl = new ArrayList<>();
        tl.add(Text.lore("<gray>Restzeit: <white>" + Text.time(match.phaseSecondsLeft())));
        tl.add(Text.lore("<gray>Wer nicht wählt, bekommt eine zufällige Karte."));
        ItemStack timer = PackItems.leer(Text.name("<#FFB13B>Draft " + offer.number() + "/" + match.config().draftRounds.size()), tl, null);
        for (int s = 48; s <= 50; s++) inventory.setItem(s, timer);
        // Status + eigene Mutationen (Spalten 6–7)
        List<Component> sl = new ArrayList<>();
        sl.add(Text.lore(picked >= 0 ? "<green>Gewählt – zurück in die Lobby" : !ready ? "<gray>Karten werden aufgedeckt …" : "<gray>Klick auf eine Karte"));
        sl.add(Component.empty());
        sl.add(Text.lore("<white>Deine Mutationen <gray>(" + ap.mutations().size() + ")"));
        if (ap.mutations().isEmpty()) sl.add(Text.lore("<dark_gray>Noch keine"));
        for (Mutation m : ap.mutations()) sl.add(Text.lore("<gray>• " + Text.color(m.rarity()) + m.name()));
        ItemStack status = PackItems.leer(Text.name("<white>Status"), sl, null);
        inventory.setItem(51, status);
        inventory.setItem(52, status);
        // Partner (2v2) in Spalte 8, sonst Status
        ArenaPlayer partner = null;
        if (ap.side() != null && ap.side().isTeam()) {
            for (ArenaPlayer o : ap.side().members()) if (o != ap) { partner = o; break; }
        }
        if (partner != null && partner.draft() != null) {
            DraftOffer po = partner.draft();
            Items head = Items.of(org.bukkit.Material.PLAYER_HEAD).skull(Bukkit.getOfflinePlayer(partner.uuid()))
                    .name("<light_purple>Karten von " + partner.name())
                    .lore(po.chosen() ? "<green>Hat gewählt" : "<yellow>Wählt noch …").blank();
            for (Mutation pm : po.cards()) {
                boolean pk = pm.id().equals(po.chosenId());
                head.lore((pk ? "<green>✔ " : "<gray>• ") + Text.color(pm.rarity()) + pm.name() + " <dark_gray>(" + pm.rarity().displayName() + ")");
            }
            head.blank().lore("<gray>Sprecht euch für Kombos ab!");
            inventory.setItem(53, head.build());
        } else {
            inventory.setItem(53, status);
        }
    }

    // ------------------------------------------------------------------ DraftView / Klicks

    @Override
    public void refresh() {
        if (picked >= 0) return;
        List<String> now = ids(cards());
        if (!now.equals(shownIds)) {
            DraftOffer o = ap.draft();
            if (o != null) o.setRevealed(false);
            setupTimeline();
            lastTitle = null;
        }
        render();
        pushTitle();
    }

    @Override
    public boolean onChosen(int index) {
        if (!isOpen()) return false;
        picked = index;
        steps.clear();
        quake = mythIntro = false;
        for (int k = 0; k < 3; k++) phase[k] = OPEN;
        ready = true;
        List<Mutation> cards = cards();
        int tier = index >= 0 && index < cards.size() ? cards.get(index).rarity().ordinal() : 0;
        // Legendär/Mythisch: großer Klang (draft.pick.4/5 = Pick + erneuter Aufdeck-Klang)
        sfx(tier >= 4 ? "draft.pick." + tier : "draft.pick", 1f);
        at(age + 26, () -> { if (isOpen()) viewer.closeInventory(); });
        render();
        pushTitle();
        return true;
    }

    @Override
    public boolean closing() { return picked >= 0; }

    @Override
    public void click(int slot, ClickType type) {
        if (picked >= 0 || !ready) return;
        if (slot < 45) {
            int k = (slot % 9) / 3;
            if (k < cards().size()) draft.choose(ap, viewer, k);
            return;
        }
        if (slot >= 45 && slot <= 47) {
            if (!canReroll()) { sfx("shop.error", 0.7f); return; }
            draft.reroll(ap, viewer);
        }
    }
}
