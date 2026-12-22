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
    /** Verflucht: Adern-Vignette + Banner. Secret: Abdunkeln, Blitz (0/1), Banner mit Funkenregen, starkes Beben. */
    private boolean curseIntro, secretBlack, secretIntro, quakeStrong;
    private int secretFlash = -1;
    /** große Animation: Art (5 Mythisch, 6 Verflucht, 7 Secret), Karte, Start-Tick, Ereignis-Takte (Herzschlag/Trommel/Glitch). */
    private int fxKind, fxPos, fxStart, fxEvIdx, fxLastEv = -999;
    private int[] fxEvents = new int[0];
    private boolean fxAfter;
    private String lastFx = "";
    private int lastFxSent;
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
        unstashItems();
        steps.clear();
        age = 0;
        picked = -1;
        quake = mythIntro = false;
        curseIntro = secretBlack = secretIntro = quakeStrong = false;
        secretFlash = -1;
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
        // die Mitte (Mythisch/Verflucht/Secret) wird immer zuletzt aufgedeckt
        if (cards.size() >= 2 && DraftService.showRank(cards.get(1).rarity()) > 0) { order.remove(Integer.valueOf(1)); order.add(1); }
        int t = 10; // 500 ms
        for (int pos : order) {
            int tier = cards.get(pos).rarity().ordinal();
            if (tier >= 3) {
                final int ct = t;
                at(t, () -> {
                    phase[pos] = CHARGE;
                    chargeFrom[pos] = ct;
                    if (tier < 5) sfx("draft.charge." + tier, 1f);
                });
                if (tier >= 5) {
                    // große Animation (Secret 10 s, Göttlich/Glitch/Evolution 8 s, Mythisch/Verflucht 7 s) – Karte öffnet beim Höhepunkt
                    final int ft = t;
                    at(t, () -> startFx(pos, tier, ft));
                    t += fxLength(tier);
                } else {
                    t += tier == 4 ? 22 : 14;
                }
            }
            final int ot = t;
            at(t, () -> {
                phase[pos] = OPEN;
                if (tier >= 2) burstUntil[pos] = ot + 19;
                sfx("draft.flip", 1f);
                if (tier < 5) sfx("draft.reveal." + tier, 1f);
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

    // ------------------------------------------------------------------ große Animationen

    /** Ticks bis zum Aufdecken (Höhepunkt): Secret 10 s, Mythisch und Verflucht 7 s. */
    private int fxLength(int tier) { return tier >= 8 ? g.layoutInt("cine_" + tier + "_len", 40) : tier == 7 ? 200 : 140; }

    /** Ticks bis zum Ende der Nachwirkung (Strahlen, Flammen, Federn …) nach dem Start. */
    private int fxEnd(int tier) { return tier >= 8 ? fxLength(tier) + 130 : tier == 7 ? 340 : 270; }

    private void startFx(int pos, int tier, int t) {
        fxKind = tier;
        fxAfter = false;
        fxPos = pos;
        fxStart = age;
        fxEvIdx = 0;
        fxLastEv = -999;
        if (tier >= 8) {
            // Göttlich, Glitch, Evolution: durchgehende Vollbild-Szene mit einem durchkomponierten Klang
            fxEvents = new int[0];
            sfx("draft.scene." + tier, 1f);
            viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.SUBTITLE, Component.empty());
            lastFx = "";
            return;
        }
        fxEvents = switch (tier) {
            case 7 -> schedule(26, 180, 8, 1.2, 0, false);     // Herzschlag wird langsamer
            case 5 -> schedule(26, 106, 13, 0.8, 2, false);    // Trommeln werden schneller
            default -> schedule(26, 112, 16, 0.82, 2, true);   // Glitches, unregelmäßig, immer dichter
        };
        sfx("draft.charge." + tier, 1f);
        viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.SUBTITLE, Component.empty());
        lastFx = "";
    }

    private static int[] schedule(int start, int end, double first, double ratio, double min, boolean jitter) {
        List<Double> iv = new ArrayList<>();
        double x = first, sum = 0;
        java.util.Random r = new java.util.Random(42);
        while (sum < end - start && iv.size() < 60) {
            double v = Math.max(min, x) * (jitter ? 0.75 + r.nextDouble() * 0.5 : 1);
            iv.add(v);
            sum += v;
            x *= ratio;
        }
        double sc = (end - start) / sum;
        int[] out = new int[iv.size()];
        double at = start;
        for (int i = 0; i < out.length; i++) { out[i] = (int) Math.round(at); at += iv.get(i) * sc; }
        return out;
    }

    private float fxProgress() { return fxEvents.length == 0 ? 0 : Math.min(1f, fxEvIdx / (float) fxEvents.length); }

    private void fxTick() {
        int e = age - fxStart;
        int D = fxLength(fxKind);
        float p = fxProgress();
        // Ereignisse (Herzschlag / Trommel / Glitch)
        while (fxEvIdx < fxEvents.length && fxEvents[fxEvIdx] <= e) {
            fxEvIdx++;
            fxLastEv = e;
            float q = fxProgress();
            switch (fxKind) {
                case 7 -> PackService.sound(viewer, "draft.secret.heart", 0.7f + 0.5f * q, 1.05f - 0.15f * q);
                case 5 -> PackService.sound(viewer, "draft.myth.drum", 0.8f + 0.3f * q, 0.9f + 0.3f * q);
                default -> {
                    PackService.sound(viewer, "draft.curse.glitch", 0.6f + 0.4f * q, 0.9f + (float) Math.random() * 0.3f);
                    if (fxEvIdx % 3 == 0) sfx("draft.curse.chain", 0.7f);
                }
            }
        }
        if (fxKind >= 8) {
            // ab hier gehört der Bildschirm der Szene: Symbole aus Menü und Inventar würden darüber liegen
            if (e == 6 && fxLength(fxKind) > 40) { stashItems(); render(); }
            if (e == D) { unstashItems(); render(); }
        } else switch (fxKind) {   // feste Klänge
            case 7 -> {
                if (e == 20) sfx("draft.secret.drone", 0.9f);
                if (e == 180) sfx("draft.secret.suck", 1f);
                if (e == D) sfx("draft.secret.boom", 1f);
                if (e == D + 7) sfx("draft.secret.choir", 1f);
            }
            case 5 -> {
                if (e == 20) sfx("draft.myth.rumble", 0.9f);
                if (e == 106) sfx("draft.myth.eclipse", 1f);
                if (e == 119) sfx("draft.myth.whistle", 1f);
                if (e == D) sfx("draft.myth.impact", 1f);
            }
            default -> {
                if (e == 20) sfx("draft.curse.drone", 0.9f);
                if (e == 112) sfx("draft.curse.void", 1f);
                if (e == D) sfx("draft.curse.burst", 1f);
            }
        }
        fxParticles(e, D, p);
        pushFx(fxLayers(e, D, p));
        if (e >= fxEnd(fxKind)) {
            // Nachwirkung vorbei: Vollbild aus, Flügel/Heiligenschein bleiben bis zur Wahl
            fxAfter = true;
            clearFxTitle();
        }
    }

    /** Vollbild-Ebenen hinter dem Menü (Title), von hinten nach vorn. */
    private List<String> fxLayers(int e, int D, float p) {
        List<String> l = new ArrayList<>();
        int since = e - fxLastEv;
        String anim = ANIM[(e / 3) % 4];
        switch (fxKind) {
            case 8, 9, 10 -> {
                if (e >= 4 && e < D + 6) l.add("fx_cine_black");
                else if (e >= D + 6) {
                    l.add("title_rays_" + fxKind + anim);
                    if (fxKind == 8) l.add("fx_feathers_" + ((e / 3) % 8));
                }
            }
            case 7 -> {
                if (e >= 20 && e < 180) {
                    l.add("fx_sdark_" + Math.min(4, (int) (p * 5)));
                    if (since < 8) l.add("fx_sbeat_" + since / 2);
                } else if (e >= 180 && e < D) {
                    l.add("fs_black");
                } else if (e >= D) {
                    l.add("title_rays_7" + anim);
                    if (e >= D + 6) l.add("fx_feathers_" + ((e / 3) % 8));
                    if (e < D + 12) l.add("fx_swave_" + Math.min(5, (e - D) / 2));
                    if (e < D + 8) l.add("fx_swhite_" + Math.min(3, (e - D) / 2));
                }
            }
            case 5 -> {
                if (e >= 20 && e < 106) {
                    l.add("fx_mheat_" + Math.min(4, (int) (p * 5)));
                    l.add("fx_mflame_" + Math.min(3, (int) (p * 4)) + "_" + (e % 12));
                    if (since < 6) l.add("fx_mpulse_" + since / 2);
                } else if (e >= 106 && e < D) {
                    l.add("fx_meclipse");
                    l.add("fx_mflame_0_" + (e % 12));
                } else if (e >= D) {
                    l.add("title_rays_5" + anim);
                    l.add("fx_mflame_" + (e < D + 35 ? 3 : 1) + "_" + (e % 12));
                    if (e < D + 10) l.add("fx_mfwave_" + Math.min(4, (e - D) / 2));
                    if (e < D + 6) l.add("fx_mgold_" + Math.min(2, (e - D) / 2));
                }
            }
            default -> {
                if (e >= 20 && e < 112) {
                    l.add("fx_cfog_" + Math.min(4, (int) (p * 5)));
                    if (p > 0.1f) l.add("fx_chands_" + Math.min(3, (int) (p * 4)) + "_" + ((e / 6) % 2));
                    l.add("fx_cscan_" + ((e / 2) % 3));
                    if (since < 6) l.add("fx_cglitch_" + ((fxEvIdx * 6 + since) % 12));
                } else if (e >= 112 && e < D) {
                    l.add(e < 131 ? "fx_cvoid" : "fs_black");
                    l.add("fx_cscan_" + ((e / 2) % 3));
                } else if (e >= D) {
                    if (e >= D + 6) l.add("title_rays_6" + anim);
                    if (e < D + 18) l.add("fx_csouls_" + Math.min(5, (e - D) / 3));
                    if (e < D + 14) l.add("fx_cglitch_" + (e % 12));
                    if (e < D + 20) l.add("fx_cscan_" + ((e / 2) % 3));
                    if (e < D + 6) l.add("fx_cflash_" + Math.min(2, (e - D) / 2));
                }
            }
        }
        return l;
    }

    /** Effekte vor den Karten (Menütitel). */
    private void fxMenuFront(GlyphString t, int e, int qx) {
        if (fxKind == 0 || e < 0) return;
        int D = fxLength(fxKind);
        int since = e - fxLastEv;
        float p = fxProgress();
        switch (fxKind) {
            case 8, 9, 10 -> {
                if (fxKind == 8 && e >= D + 6 && picked < 0) menuGlyph(t, "sx_halo_" + ((e / 6) % 4), qx);
            }
            case 7 -> {
                if (e >= 20 && e < 180 && since < 8) menuGlyph(t, "sx_ring_" + since / 2, qx);
                if (e >= 180 && e < D) menuGlyph(t, "sx_suck_" + ((e / 2) % 4), qx);
                if (e >= D + 4 && picked < 0) menuGlyph(t, "sx_halo_" + ((e / 6) % 4), qx);
                if (e >= D + 4 && e < D + 60) {
                    t.glyph(anim("secret_sparks", 2), g.pos("secret_sparks_a", "secret_sparks_x", -10));
                    t.glyphCentered(anim("secret_banner", 3), 88 + qx);
                }
            }
            case 5 -> {
                if (e >= 120 && e < 136) menuGlyph(t, "mx_meteor_" + Math.min(7, (e - 120) / 2), 0);
                if (e >= D + 2 && e < D + 56 && picked < 0) menuGlyph(t, "mx_banner_" + Math.min(3, (e - D - 2) / 4), qx);
            }
            default -> {
                if (e >= 20 && e < D) {
                    boolean bright = p >= 0.5f || e >= 112;
                    menuGlyph(t, (bright ? "cx_runes_" : "cx_runesd_") + ((e / 2) % 4), qx);
                    if (p > 0.15f || e >= 112) menuGlyph(t, "cx_chains_" + ((e / 3) % 2), qx);
                }
                if (e >= 112 && e < D) menuGlyph(t, "cx_vortex_" + Math.min(4, (e - 112) / 5), qx);
                if (e >= D && e < D + 12) menuGlyph(t, "cx_shatter_" + Math.min(3, (e - D) / 3), qx);
                if (e >= D + 4 && e < D + 60 && picked < 0) {
                    int gq = (e / 3) % 14;
                    menuGlyph(t, "cx_banner_" + (gq == 0 ? 1 : gq == 1 ? 2 : 0), qx);
                }
            }
        }
    }

    private void menuGlyph(GlyphString t, String name, int dx) {
        Glyphs.Glyph gl = g.glyph(name);
        if (gl == null) return;
        t.glyph(name, (gl.hasX() ? gl.x() : 0) + dx);
    }

    /** Menü zuckt bei Herzschlag/Trommel/Glitch und bebt beim Höhepunkt. */
    private int fxShake() {
        if (fxKind == 0) return 0;
        int e = age - fxStart;
        int D = fxLength(fxKind);
        if (fxKind >= 8) return 0;
        if (e >= D && e < D + 22) return QUAKE[age % QUAKE.length] * 2;
        int since = e - fxLastEv;
        if (since >= 0 && since < 4) {
            int[] thump = fxKind == 6 ? new int[]{-5, 4, -2, 1} : new int[]{2, -2, 1, 0};
            return thump[since];
        }
        return 0;
    }

    private void pushFx(List<String> names) {
        String key = String.join(",", names);
        if (key.equals(lastFx) && age - lastFxSent < 30) return;
        if (names.isEmpty()) {
            if (!lastFx.isEmpty()) clearFxTitle();
            return;
        }
        if (lastFx.isEmpty()) {
            viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.TIMES,
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ZERO, java.time.Duration.ofSeconds(3), java.time.Duration.ofMillis(400)));
        }
        net.kyori.adventure.text.TextComponent.Builder b = Component.text();
        for (String n : names) b.append(de.marc.arena.game.ui.Screen.overlay(n, null));
        viewer.sendTitlePart(net.kyori.adventure.title.TitlePart.TITLE, b.build());
        lastFx = key;
        lastFxSent = age;
    }

    private void clearFxTitle() {
        if (lastFx.isEmpty()) return;
        viewer.clearTitle();
        lastFx = "";
    }

    /** Partikel im Blickfeld hinter dem Menü (nur für den Spieler sichtbar). */
    private void fxParticles(int e, int D, float p) {
        java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
        switch (fxKind) {
            case 8 -> { if (e > D && e % 5 == 0) view(org.bukkit.Particle.END_ROD, r.nextDouble(-3.5, 3.5), 2.2, 1, 0.01); }
            case 9 -> {
                if (e > D && e % 4 == 0) viewDust(r.nextBoolean() ? 0x35F2FF : 0xFF3EC8, r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 2), 1.6f);
            }
            case 10 -> {
                if (e > D && e % 4 == 0) view(org.bukkit.Particle.CHERRY_LEAVES, r.nextDouble(-3.5, 3.5), 2.2, 1, 0.01);
            }
            case 7 -> {
                if (e >= 20 && e < 180 && e % 4 == 0) view(org.bukkit.Particle.END_ROD, r.nextDouble(-3, 3), r.nextDouble(-1.5, 1.5), 1, 0.02);
                if (e == D) {
                    int[] cols = {0xFF6BD5, 0xFFE14D, 0x7CFF8A, 0x4DFFF3, 0x8B7BFF};
                    for (int i = 0; i < 60; i++) viewDust(cols[i % 5], r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 2), 2f);
                    for (int i = 0; i < 6; i++) view(org.bukkit.Particle.FIREWORK, r.nextDouble(-3, 3), r.nextDouble(-1.5, 1.5), 12, 0.15);
                }
                if (e > D && e < D + 120 && e % 5 == 0) view(org.bukkit.Particle.END_ROD, r.nextDouble(-3.5, 3.5), 2.2, 1, 0.01);
            }
            case 5 -> {
                if (e >= 20 && e < 106 && e % 3 == 0) {
                    for (int i = 0; i < 1 + (int) (p * 4); i++) view(org.bukkit.Particle.FLAME, r.nextDouble(-3.5, 3.5), -2.2, 1, 0.04);
                    if (r.nextFloat() < p * 0.5f) view(org.bukkit.Particle.LAVA, r.nextDouble(-3, 3), -2, 1, 0);
                }
                if (e == D) {
                    view(org.bukkit.Particle.EXPLOSION, 0, 0, 3, 0.3);
                    for (int i = 0; i < 30; i++) view(org.bukkit.Particle.LAVA, r.nextDouble(-3, 3), r.nextDouble(-2, 1), 1, 0);
                    for (int i = 0; i < 40; i++) view(org.bukkit.Particle.FLAME, r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 2), 2, 0.12);
                }
                if (e > D && e < D + 120 && e % 3 == 0) view(org.bukkit.Particle.SMALL_FLAME, r.nextDouble(-3.5, 3.5), -2.2, 2, 0.04);
            }
            default -> {
                if (e >= 20 && e < 112 && e % 4 == 0) {
                    view(org.bukkit.Particle.SOUL, r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 0), 1, 0.02);
                    if (r.nextFloat() < p) view(org.bukkit.Particle.SCULK_SOUL, r.nextDouble(-3.5, 3.5), r.nextDouble(-2, 1), 1, 0.02);
                }
                if (e == D) {
                    for (int i = 0; i < 40; i++) view(org.bukkit.Particle.SOUL, r.nextDouble(-3, 3), r.nextDouble(-2, 2), 1, 0.08);
                    for (int i = 0; i < 25; i++) view(org.bukkit.Particle.SCULK_SOUL, r.nextDouble(-3, 3), r.nextDouble(-2, 2), 1, 0.06);
                    view(org.bukkit.Particle.SQUID_INK, 0, 0, 40, 0.2);
                }
                if (e > D && e < D + 120 && e % 6 == 0) view(org.bukkit.Particle.SOUL, r.nextDouble(-3.5, 3.5), -1.8, 1, 0.03);
            }
        }
    }

    private org.bukkit.Location viewAt(double right, double up) {
        org.bukkit.Location eye = viewer.getEyeLocation();
        org.bukkit.util.Vector f = eye.getDirection().normalize();
        org.bukkit.util.Vector rgt = f.clone().crossProduct(new org.bukkit.util.Vector(0, 1, 0));
        if (rgt.lengthSquared() < 1e-6) rgt = new org.bukkit.util.Vector(1, 0, 0);
        rgt.normalize();
        org.bukkit.util.Vector u = rgt.clone().crossProduct(f).normalize();
        return eye.add(f.multiply(4.5)).add(rgt.multiply(right)).add(u.multiply(up));
    }

    private void view(org.bukkit.Particle part, double right, double up, int count, double speed) {
        try { viewer.spawnParticle(part, viewAt(right, up), count, 0.2, 0.2, 0.2, speed); } catch (Throwable ignored) {}
    }

    private void viewDust(int rgb, double right, double up, float size) {
        try {
            viewer.spawnParticle(org.bukkit.Particle.DUST, viewAt(right, up), 1, 0.3, 0.3, 0.3, 0,
                    new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(rgb), size));
        } catch (Throwable ignored) {}
    }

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
        if (picked < 0 && match.phase() == Phase.PREPARATION && !match.waitingForReady()) {
            int secs = match.phaseSecondsLeft();
            if (secs != lastTickSecond) {
                lastTickSecond = secs;
                if (secs <= 10 && secs > 0) sfx("draft.tick", 0.8f);
                renderBar();
            }
        }
        if (fxKind != 0 && !fxAfter) fxTick();
        boolean animating = quake || mythIntro || curseIntro || secretBlack || secretIntro || secretFlash >= 0 || fxKind != 0 || fxAfter || !steps.isEmpty();
        if (animating || age % 2 == 0) pushTitle();
    }

    private void cancel() {
        if (task != null) { task.cancel(); task = null; }
    }

    @Override
    public void onClose() {
        cancel();
        unstashItems();
        if (fxKind >= 8 && age - fxStart < fxLength(fxKind))
            viewer.stopSound(net.kyori.adventure.sound.SoundStop.named(net.kyori.adventure.key.Key.key("mutationsarena", "draft.scene." + fxKind)));
        if (fxKind != 0 && picked < 0) clearFxTitle();
        fxKind = 0;
    }

    private void sfx(String key, float volume) { PackService.sound(viewer, key, volume, 1f); }

    // ------------------------------------------------------------------ Titel (Glyphen)

    private int cardX(int k) { return g.layoutListInt("card_x", k, 9 + k * 54); }

    private int cardW() { return g.layoutInt("card_w", 50); }

    private int cardCx(int k) { return g.layoutListInt("card_center_x", k, cardX(k) + cardW() / 2); }

    /** Animierte Variante (Name_a … _d), sonst der Grundname. */
    private String anim(String base, int speed) {
        String a = base + ANIM[(age / speed) % 4];
        return g.has(a) ? a : base;
    }

    /**
     * Karten-Glyph: das x der Glyphen-Tabelle ist relativ zum linken Kartenrand (card_x),
     * ohne x wird der Glyph auf der Kartenmitte zentriert.
     */
    private void cardGlyph(GlyphString t, String name, int k, int dx) {
        Glyphs.Glyph gl = g.glyph(name);
        if (gl == null) return;
        if (gl.hasX()) t.glyph(name, cardX(k) + gl.x() + dx);
        else t.glyphCentered(name, cardCx(k) + dx);
    }

    // ------------------------------------------------------------------ Vollbild-Szenen (Göttlich, Glitch, Evolution)

    /** Nummer des Szenenbilds zum Zeitpunkt e (Ticks seit Start) oder -1. */
    private int cineFrame(int e) {
        if (fxKind < 8 || e < 0) return -1;
        int n = g.layoutInt("cine_" + fxKind + "_n", 0), at = -1;
        if (n == 0 || e >= g.layoutListInt("cine_" + fxKind + "_at", n, 0)) return -1;   // letzter Eintrag = Ende
        for (int i = 0; i < n && g.layoutListInt("cine_" + fxKind + "_at", i, 0) <= e; i++) at = i;
        return at;
    }

    private static String nnn(int i) { return i < 10 ? "00" + i : i < 100 ? "0" + i : "" + i; }

    /** Szenenbild samt Kartenaufschrift über alles legen. */
    private void cinePaint(GlyphString t, int e) {
        int f = cineFrame(e);
        List<Mutation> cards = cards();
        if (f < 0 || fxPos >= cards.size()) return;
        String id = cards.get(fxPos).id();
        menuGlyph(t, "cine_" + fxKind + "_" + nnn(f), 0);
        if (fxKind == 10) menuGlyph(t, "cine_evo_" + id + "_" + nnn(f), 0);
        int from = g.layoutInt("cine_" + fxKind + "_card", 9999);
        if (e >= from && e < fxLength(fxKind)) {
            // Glitch: Aufschrift springt kurz; Evolution: Symbol zeigt nacheinander alle drei Stufen
            int v = fxKind == 9 ? ((e / 3) % 9 == 0 ? 1 : 0) : fxKind == 10 ? ((e - from) / 14) % 3 : 0;
            menuGlyph(t, "cine_card_" + id + "_" + v, 0);
        }
    }

    private org.bukkit.inventory.ItemStack[] stash;

    /** Hotbar während der Szene leeren (die Symbole lägen sonst über dem Bild) … */
    private void stashItems() {
        if (stash != null) return;
        stash = viewer.getInventory().getContents();
        viewer.getInventory().clear();
    }

    /** … und danach unverändert zurückgeben, außer das Match hat inzwischen ein neues Inventar vergeben. */
    private void unstashItems() {
        if (stash == null) return;
        if (viewer.getInventory().isEmpty()) viewer.getInventory().setContents(stash);
        stash = null;
    }

    private String buildTitle() {
        GlyphString t = GlyphString.menuTitle(g);
        int ce = fxKind >= 8 ? age - fxStart : -1;
        if (ce >= 6 && ce < fxLength(fxKind) && cineFrame(ce) >= 0) {   // Szene deckt das ganze Menü ab
            cinePaint(t, ce);
            return t.build();
        }
        int qx = quake ? QUAKE[age % QUAKE.length] * (quakeStrong ? 2 : 1) : 0;
        qx += fxShake();
        List<Mutation> cards = cards();
        DraftOffer offer = ap.draft();

        int fe = fxKind != 0 ? age - fxStart : -1;
        // hinter dem Menü: Engelsflügel (Secret), Sonne (Mythisch)
        if (fxKind == 7 && fe >= fxLength(7) + 2 && picked < 0) {
            int w = fe - fxLength(7) - 2;
            String f = w < 10 ? "e" + w : "f" + ((w - 10) % 16);
            menuGlyph(t, "sx_wing_l_" + f, qx);
            menuGlyph(t, "sx_wing_r_" + f, qx);
        }
        if (fxKind == 5 && fe >= 106 && fe < fxLength(5) + 4) {
            int se = fe - 106;
            menuGlyph(t, se < 4 ? "mx_sunin_0" : se < 8 ? "mx_sunin_1" : "mx_sun_" + ((se / 3) % 4), 0);
        }
        t.glyph("draft_bg", g.pos("draft_bg", "draft_bg_x", -10) + qx);
        if (fxKind == 7 && fe >= fxLength(7) + 4 && picked < 0) menuGlyph(t, "sx_holy", qx);

        // Lichtstrahlen hinter allen Karten (Legendär/Mythisch offen)
        int rk = raysCard(cards);
        if (rk >= 0) cardGlyph(t, anim("rays_" + cards.get(rk).rarity().ordinal(), cards.get(rk).rarity().ordinal() == 6 ? 5 : 3), rk, qx);
        // Secret: alles außer den Karten versinkt im Dunkel
        if (secretBlack) t.glyph("secret_black", g.pos("secret_black", "secret_black_x", -10));

        // Kopfzeile + Restzeit (Vanilla-Zeile des Menütitels)
        if (offer != null && g.line("title") != null) {
            t.color("§7");
            t.text("title", "Draft " + offer.number() + "/" + match.config().draftRounds.size(), 8 + qx);
            if (match.waitingForReady()) {
                int[] rc = match.readyCount();
                t.color("§a");
                t.textRight("title", "Bereit " + rc[0] + "/" + rc[1], g.layoutInt("timer_text_right", 117) + qx);
            } else if (match.phase() == Phase.PREPARATION) {
                int secs = match.phaseSecondsLeft();
                t.color(secs <= 10 ? "§c" : "§6");
                t.textRight("title", secs + " s", g.layoutInt("timer_text_right", 117) + qx);
            }
            t.white();
        }

        for (int k = 0; k < 3 && k < cards.size(); k++) {
            Mutation m = cards.get(k);
            int tier = m.rarity().ordinal();
            if (phase[k] != OPEN) {
                String back = "card_back";
                int jitter = 0;
                if (phase[k] == CHARGE) {
                    back = g.first("card_back_charge_" + tier, "card_back");
                    jitter = ((age - chargeFrom[k]) % 2 == 0) ? 1 : -1;
                    if (tier >= 5) jitter *= 2;
                    if (fxKind == 7 && fxPos == k && age - fxStart >= 180) jitter *= 2;
                }
                cardGlyph(t, back, k, qx + jitter);
                continue;
            }
            cardGlyph(t, tier >= 4 ? anim("card_frame_" + tier, 3) : "card_frame_" + tier, k, qx);
            cardGlyph(t, m.kind() == MutationKind.ACTIVE ? "badge_active" : "badge_passive", k, qx);
            cardGlyph(t, "pips_" + m.rarity().tier(), k, qx);
            cardName(t, m, cardCx(k) + qx);
            if (burstUntil[k] >= age && tier >= 2) cardGlyph(t, "card_burst_" + tier, k, qx);
            if (picked >= 0) cardGlyph(t, picked == k ? "card_selected" : "card_dim", k, qx);
        }

        // Leiste: Timer + Reroll + Status
        String timer = "timer_" + timerStage();
        t.glyph(timer, g.pos(timer, "timer_x", 120) + qx);
        String reroll = canReroll() ? "reroll_on" : "reroll_off";
        t.glyph(reroll, g.pos(reroll, "reroll_x", 7) + qx);
        Glyphs.Line st = g.line("draft_status");
        if (st != null) {
            String status = picked >= 0 ? "Gewählt!" : !ready ? "Aufdecken …" : "Karte wählen!";
            int sx = g.layoutInt("draft_status_x", 84);
            status = fit(st, status, g.layoutInt("draft_status_right", 170) - sx);
            t.color(picked >= 0 ? "§a" : "§7");
            t.text("draft_status", status, sx + qx);
            t.white();
        }

        fxMenuFront(t, fe, qx);
        if (ce >= 0) cinePaint(t, ce);
        // Verflucht: Adern kriechen (4 Stufen), Banner
        if (curseIntro) {
            t.glyph(anim("curse_flash", 4), g.pos("curse_flash_a", "curse_flash_x", -10));
            t.glyphCentered("curse_banner", 88 + qx / 2);
        }
        // Secret: Funkenregen + Prisma-Banner, darüber der Blitz
        if (secretIntro) {
            t.glyph(anim("secret_sparks", 2), g.pos("secret_sparks_a", "secret_sparks_x", -10));
            t.glyphCentered(anim("secret_banner", 3), 88 + qx);
        }
        if (secretFlash >= 0) t.glyph("secret_flash_" + secretFlash, g.pos("secret_flash_0", "secret_flash_x", -10));
        // Mythisch: Vignette flackert, Banner knallt
        if (mythIntro) {
            if ((age / 2) % 2 == 0) t.glyph("myth_flash", g.pos("myth_flash", "myth_flash_x", -10));
            int bx = g.pos("myth_banner", "myth_banner_x", Integer.MIN_VALUE);
            if (bx != Integer.MIN_VALUE) t.glyph("myth_banner", bx + qx);
            else t.glyphCentered("myth_banner", 88 + qx);
        }
        return t.build();
    }

    /** Name auf der Karte: eine Zeile, sonst zwei Zeilen, sonst klein (ein/zwei Zeilen), sonst gekürzt. */
    private void cardName(GlyphString t, Mutation m, int cx) {
        String name = m.name();
        int max = Math.max(g.layoutInt("card_name_max_width", g.layoutInt("card_name_max", cardW() - 8)), cardW() - 6);
        String color = PackItems.legacy(m.rarity());
        t.color(color);
        try {
            // 1) normale Größe, eine Zeile
            if (fits("card_name", name, max)) { t.textCentered("card_name", name, cx); return; }
            // 2) festgelegte Trennstelle (Wortfuge, card-name-breaks.txt): normal, sonst klein
            String[] fixed = BREAKS.get(name);
            if (fixed != null) {
                if (g.line("card_name_2") != null && fits("card_name", fixed[0], max) && fits("card_name_2", fixed[1], max)) {
                    t.textCentered("card_name", fixed[0], cx);
                    t.textCentered("card_name_2", fixed[1], cx);
                    return;
                }
                if (g.line("card_name_small_2") != null && fits("card_name_small", fixed[0], max) && fits("card_name_small_2", fixed[1], max)) {
                    t.textCentered("card_name_small", fixed[0], cx);
                    t.textCentered("card_name_small_2", fixed[1], cx);
                    return;
                }
            }
            // 3) automatisch zwei Zeilen (an Leerzeichen, sonst mit Trennstrich)
            if (g.line("card_name_2") != null) {
                String[] two = wrapTwo(name, "card_name", "card_name_2", max);
                if (two != null) {
                    t.textCentered("card_name", two[0], cx);
                    t.textCentered("card_name_2", two[1], cx);
                    return;
                }
            }
            // 3) kleine Schrift, eine oder zwei Zeilen
            if (fits("card_name_small", name, max)) { t.textCentered("card_name_small", name, cx); return; }
            if (g.line("card_name_small_2") != null && g.line("card_name_small") != null) {
                String[] two = wrapTwo(name, "card_name_small", "card_name_small_2", max);
                if (two != null) {
                    t.textCentered("card_name_small", two[0], cx);
                    t.textCentered("card_name_small_2", two[1], cx);
                    return;
                }
            }
            Glyphs.Line line = g.line("card_name");
            if (line != null) t.textCentered("card_name", fit(line, name, max), cx);
        } finally {
            t.white();
        }
    }

    /**
     * Teilt einen Namen auf zwei Zeilen: zuerst an Leerzeichen (möglichst ausgewogen), sonst wird das
     * längste Wort mit Trennstrich geteilt. null, wenn es nicht passt.
     */
    private String[] wrapTwo(String name, String l1, String l2, int max) {
        String[] best = null;
        int bestScore = Integer.MAX_VALUE;
        // an Leerzeichen
        for (int i = name.indexOf(' '); i > 0; i = name.indexOf(' ', i + 1)) {
            String a = name.substring(0, i), b = name.substring(i + 1);
            if (fits(l1, a, max) && fits(l2, b, max)) {
                int score = Math.abs(a.length() - b.length());
                if (score < bestScore) { bestScore = score; best = new String[]{a, b}; }
            }
        }
        if (best != null) return best;
        // mit Trennstrich (mindestens 3 Buchstaben je Teil, nicht nach Leerzeichen trennen)
        for (int i = 3; i <= name.length() - 3; i++) {
            char before = name.charAt(i - 1), after = name.charAt(i);
            if (before == ' ' || after == ' ' || before == '-') continue;
            String a = name.substring(0, i) + "-", b = name.substring(i);
            if (a.contains(" ") && b.contains(" ")) continue;
            if (fits(l1, a, max) && fits(l2, b, max)) {
                int score = Math.abs(a.length() - b.length()) * 2 + (isVowel(before) && !isVowel(after) ? 0 : 1);
                if (score < bestScore) { bestScore = score; best = new String[]{a, b}; }
            }
        }
        return best;
    }

    private static boolean isVowel(char c) { return "aeiouäöüyAEIOUÄÖÜY".indexOf(c) >= 0; }

    /** Name → {Zeile 1 (mit Trennstrich, außer bei Leerzeichen), Zeile 2} aus card-name-breaks.txt. */
    private static final java.util.Map<String, String[]> BREAKS = loadBreaks();

    private static java.util.Map<String, String[]> loadBreaks() {
        java.util.Map<String, String[]> map = new java.util.HashMap<>();
        try (java.io.InputStream in = PackDraftMenu.class.getClassLoader().getResourceAsStream("card-name-breaks.txt")) {
            if (in == null) return map;
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\\|");
                if (p.length != 3) continue;
                boolean atSpace = p[0].length() > p[1].length() && p[0].charAt(p[1].length()) == ' ';
                map.put(p[0], new String[]{atSpace ? p[1] : p[1] + "-", p[2]});
            }
        } catch (java.io.IOException ignored) {
        }
        return map;
    }

    private boolean fits(String line, String text, int max) {
        Glyphs.Line l = g.line(line);
        return l != null && l.width(text) <= max;
    }

    /** Teilt am Leerzeichen (oder Bindestrich) nahe der Mitte. */
    private static String[] split(String name) {
        int best = -1;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if ((c == ' ' || c == '-') && (best < 0 || Math.abs(i - name.length() / 2) < Math.abs(best - name.length() / 2))) best = i;
        }
        if (best <= 0) return null;
        boolean dash = name.charAt(best) == '-';
        return new String[]{name.substring(0, dash ? best + 1 : best).trim(), name.substring(best + 1).trim()};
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
            de.marc.arena.game.pack.MenuTitles.set(viewer, title);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Items (Klickflächen + Tooltips)

    @Override
    public void render() {
        inventory.clear();
        if (stash != null) return;   // Vollbild-Szene läuft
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
        if (offer == null || stash != null) return;
        // Reroll (Spalten 0–2)
        boolean free = offer.freeRerolls() > 0;
        List<Component> rl = new ArrayList<>();
        rl.add(Text.lore(free ? "<green>1 freier Reroll verfügbar" : "<gray>Freier Reroll verbraucht"));
        rl.add(Text.lore("<gray>Reroll-Tokens: <white>" + ap.rerollTokens() + " <dark_gray>(Shop, " + match.config().rerollTokenPrice + " Gold)"));
        rl.add(Text.lore(canReroll() ? "<aqua>Klick: drei neue Karten" : !ready ? "<gray>Warte, bis alle Karten offen sind" : "<red>Kein Reroll mehr"));
        ItemStack reroll = PackItems.leer(Text.name(canReroll() ? "<aqua><bold>Neu würfeln" : "<gray>Neu würfeln"), rl, null);
        for (int s = 45; s <= 48; s++) inventory.setItem(s, reroll);
        // Timer (Spalten 3–5)
        List<Component> tl = new ArrayList<>();
        tl.add(Text.lore("<gray>Restzeit: <white>" + Text.time(match.phaseSecondsLeft())));
        tl.add(Text.lore("<gray>Wer nicht wählt, bekommt eine zufällige Karte."));
        ItemStack timer = PackItems.leer(Text.name("<#FFB13B>Draft " + offer.number() + "/" + match.config().draftRounds.size()), tl, null);
        // Mitte der Leiste ohne Tooltip: dort steht der Mauszeiger beim Öffnen und würde die Karten verdecken
        ItemStack quiet = timer.clone();
        quiet.editMeta(meta -> meta.setHideTooltip(true));
        inventory.setItem(49, quiet);
        inventory.setItem(50, timer);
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
        unstashItems();
        fxKind = 0;
        fxAfter = false;
        quake = mythIntro = false;
        curseIntro = secretBlack = secretIntro = quakeStrong = false;
        secretFlash = -1;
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
        if (slot >= 45 && slot <= 48) {
            if (!canReroll()) { sfx("shop.error", 0.7f); return; }
            draft.reroll(ap, viewer);
        }
    }
}
