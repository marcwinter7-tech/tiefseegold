package de.marc.arena.game.ui;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.StatType;
import de.marc.arena.game.Keys;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Bout;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.pack.GlyphString;
import de.marc.arena.game.pack.Glyphs;
import de.marc.arena.game.pack.PackItems;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.pack.VanillaWidth;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kampf-HUD (docs/design/HUD-DESIGN.md): Gold als Erfahrungsstufe, Erfahrungsleiste = Rundenfortschritt,
 * Actionbar mit den 6 Mutations-Karten (nur mit Pack) bzw. Abklingzeit-Text, Schadenszahlen,
 * Kill-Einblendung und Gold-Sound. Vanilla-Sounds bleiben unverändert.
 */
public final class HudView {

    private static final String[] ANIM = {"_a", "_b", "_c", "_d"};

    private final Match match;
    private final Map<TextDisplay, Integer> numbers = new HashMap<>();
    private final Map<UUID, String> lastBar = new HashMap<>();
    private final Map<UUID, Integer> lastBarTick = new HashMap<>();
    private final Map<String, Boolean> wasCooling = new HashMap<>();

    public HudView(Match match) { this.match = match; }

    private static Glyphs g() { return PackService.glyphs(); }

    // ------------------------------------------------------------------ Takt (alle 2 Ticks)

    public void tick(long ticks) {
        for (ArenaPlayer ap : match.players()) {
            Player p = ap.player();
            if (p == null) continue;
            if (ticks % 10 == 0) experience(ap, p);
            if (showsCards(ap, p)) {
                updateFlashes(ap);
                send(ap, p, false);
            } else if (ticks % 10 == 0 && ap.aliveInRound()) {
                match.abilities().showStatus(ap, p);
            }
        }
        if (ticks % 2 == 0) tickNumbers();
    }

    /** Gold = Erfahrungsstufe, Leiste = Fortschritt der Phase/Runde (nicht im Testmodus). */
    private void experience(ArenaPlayer ap, Player p) {
        if (match.isSandbox() || match.finished()) return;
        if (p.getLevel() != ap.gold()) p.setLevel(ap.gold());
        float progress = Math.max(0f, Math.min(0.999f, 1f - match.phaseProgress()));
        if (Math.abs(p.getExp() - progress) > 0.002f) p.setExp(progress);
    }

    /** Beim Matchende: Stufe/Leiste wieder normal (Lobby). */
    public void resetExperience(Player p) {
        p.setLevel(0);
        p.setExp(0f);
    }

    // ------------------------------------------------------------------ Actionbar

    /** Zeigt dieser Spieler die Mutations-Karten in der Actionbar? */
    public boolean showsCards(ArenaPlayer ap, Player p) {
        return ap != null && p != null && !ap.mutations().isEmpty() && p.getGameMode() != GameMode.SPECTATOR
                && PackService.active(p) && g().has("mut_frame_0") && (match.isFighting(p) || match.isSandbox());
    }

    public void sendNow(ArenaPlayer ap, Player p) { send(ap, p, true); }

    private void send(ArenaPlayer ap, Player p, boolean force) {
        Component bar = buildBar(ap, p);
        String key = net.kyori.adventure.text.serializer.gson.GsonComponentSerializer.gson().serialize(bar);
        int now = Bukkit.getCurrentTick();
        UUID id = p.getUniqueId();
        // Actionbar verblasst nach ~3 s – spätestens alle 1,5 s erneut senden
        if (!force && key.equals(lastBar.get(id)) && now - lastBarTick.getOrDefault(id, 0) < 30) return;
        lastBar.put(id, key);
        lastBarTick.put(id, now);
        p.sendActionBar(bar);
    }

    private void updateFlashes(ArenaPlayer ap) {
        int now = Bukkit.getCurrentTick();
        for (Mutation m : ap.mutations()) {
            if (m.kind() != MutationKind.ACTIVE) continue;
            String k = ap.uuid() + ":" + m.id();
            boolean cooling = match.abilities().remainingTicks(ap, m.id()) > 0;
            if (Boolean.TRUE.equals(wasCooling.get(k)) && !cooling) ap.readyFlash().put(m.id(), now + 10);
            wasCooling.put(k, cooling);
        }
    }

    private Component buildBar(ArenaPlayer ap, Player p) {
        Glyphs g = g();
        GlyphString s = new GlyphString(g);
        int x0 = g.layoutInt("hud_mut_x0", 94);
        int step = g.layoutInt("hud_mut_step", 18);
        int iconAdv = g.layoutInt("hud_icon_advance", 10);
        int mw = g.layoutInt("hud_mut_w", 16);
        int now = Bukkit.getCurrentTick();
        int age = now / 3;
        int i = 0;
        for (Mutation m : ap.mutations()) {
            if (i >= 6) break;
            int x = x0 + i * step;
            int tier = m.rarity().ordinal();
            String frame = "mut_frame_" + tier;
            if (tier >= 4) {
                String a = frame + ANIM[age % 4];
                if (g.has(a)) frame = a;
            }
            rel(s, frame, x, 0);
            Glyphs.Glyph icon = g.icon(m.icon().name());
            if (icon != null) {
                int adv = icon.advance() > 0 ? icon.advance() : iconAdv;
                int w = Math.max(0, adv - 1);
                int dx = g.layoutInt("hud_icon_dx", Integer.MIN_VALUE);
                // Symbol im Kartenfeld zentrieren (hud_icon_dx gilt für 10 px breite Symbole)
                int ix = dx != Integer.MIN_VALUE ? x + dx + (iconAdv - adv) / 2 : x + (mw - w) / 2;
                s.raw(icon.chars(), adv, ix);
            }
            if (m.kind() == MutationKind.ACTIVE) {
                int remaining = match.abilities().remainingTicks(ap, m.id());
                if (remaining > 0) {
                    int total = Math.max(1, cooldownTicks(ap, m));
                    int stage = Math.max(1, Math.min(8, (int) Math.ceil(8.0 * remaining / total)));
                    rel(s, "mut_cd_" + stage, x, g.layoutInt("hud_cd_dx", 1));
                    s.textCentered("hud_cd", String.valueOf((int) Math.ceil(remaining / 20.0)), x + g.layoutInt("hud_cd_dx_center", mw / 2));
                } else if (ap.readyFlash().getOrDefault(m.id(), 0) > now) {
                    rel(s, "mut_ready", x, 0);
                }
                int slot = abilitySlot(p, m.id());
                if (slot == 7 || slot == 8) rel(s, "mut_key_" + (slot + 1), x, g.layoutInt("hud_key_dx", mw - 5));
            }
            i++;
        }
        Component glyphs = PackItems.glyphs(s.buildCentered());

        Component text = textPart(ap, p);
        if (text == null) return glyphs;
        int w = VanillaWidth.of(text);
        Component pre = PackItems.glyphs(g.space(-w / 2));
        Component post = PackItems.glyphs(g.space(-(w - w / 2)));
        return Component.empty().append(glyphs).append(pre).append(text).append(post);
    }

    /** Glyph relativ zum Kartenfeld: x der Glyphen-Tabelle, sonst def. */
    private static void rel(GlyphString s, String name, int x, int def) {
        Glyphs.Glyph gl = g().glyph(name);
        if (gl == null) return;
        s.glyph(name, x + (gl.hasX() ? gl.x() : def));
    }

    private int cooldownTicks(ArenaPlayer ap, Mutation m) {
        double cdr = Math.min(0.6, Math.max(0, ap.stats().get(StatType.COOLDOWN_REDUCTION)));
        return (int) Math.round(m.cooldownSeconds() * (1 - cdr) * 20);
    }

    private static int abilitySlot(Player p, String id) {
        for (int i = 0; i < 9; i++) if (id.equals(Items.tag(p.getInventory().getItem(i), Keys.ABILITY))) return i;
        return -1;
    }

    /** Text-Zeile: aktuelle Meldung, sonst Feuerring-Warnung, sonst Abklingzeiten der aktiven Mutationen. */
    private Component textPart(ArenaPlayer ap, Player p) {
        if (Bukkit.getCurrentTick() < ap.actionBarLockUntil() && ap.actionBarMessage() != null) return ap.actionBarMessage();
        Bout bout = ap.bout();
        if (match.phase() == Phase.COMBAT && bout != null && bout.instance() != null && !bout.ended()) {
            try {
                if (!bout.instance().insideRing(p.getLocation()) && !(p.getVehicle() instanceof org.bukkit.entity.ItemDisplay)) return Text.mm(bout.instance().ringWarning());
            } catch (Exception ignored) {}
        }
        List<String> parts = new ArrayList<>();
        for (Mutation m : ap.mutations()) {
            if (m.kind() != MutationKind.ACTIVE) continue;
            int r = match.abilities().remainingTicks(ap, m.id());
            parts.add(r > 0 ? "<gray>" + m.name() + " <white>" + (int) Math.ceil(r / 20.0) + " s"
                    : Text.color(m.rarity()) + m.name() + " <green>bereit");
        }
        if (parts.isEmpty()) return null;
        return Text.mm(String.join(" <dark_gray>· ", parts));
    }

    // ------------------------------------------------------------------ Gold

    /** Gold-Gewinn: Pack-Sound + Vanilla-Orb-Pling (Pitch 1,25), goldene Funken. */
    public void goldGained(ArenaPlayer ap, Player p, int amount) {
        int now = Bukkit.getCurrentTick();
        if (now - ap.lastGoldSoundTick() < 6) return;
        ap.setLastGoldSoundTick(now);
        PackService.sound(p, "hud.gold", 0.8f, 1f);
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.25f);
        try {
            p.spawnParticle(Particle.WAX_OFF, p.getLocation().add(0, 1.2, 0), 10, 0.35, 0.4, 0.35, 0.5);
        } catch (Throwable ignored) {}
        if (!match.isSandbox()) p.setLevel(ap.gold());
    }

    // ------------------------------------------------------------------ Kill

    /** Große Einblendung für den Killer. */
    public void killTitle(Player killer, String victimName, int gold) {
        String sub = victimName + (gold > 0 ? " <dark_gray>· <gold>+" + gold + " Gold" : "");
        Glyphs.Glyph skull = g().glyph("title_kill");
        Component title = PackService.active(killer) && skull != null
                ? PackItems.glyphs(skull.chars())
                : Text.mm("<red><bold>AUSGESCHALTET");
        if (PackService.active(killer) && skull != null) sub = "<red><bold>AUSGESCHALTET</bold> <dark_gray>· " + sub;
        killer.showTitle(Title.title(title, Text.mm(sub),
                Title.Times.times(Duration.ofMillis(80), Duration.ofMillis(1300), Duration.ofMillis(350))));
    }

    // ------------------------------------------------------------------ Schadenszahlen

    /** Schwebende Schadenszahl, nur für den Angreifer sichtbar. */
    public void damageNumber(Player attacker, LivingEntity victim, double damage, boolean crit) {
        if (attacker == null || victim == null || damage < 0.05 || attacker.equals(victim)) return;
        try {
            Location at = victim.getLocation().add(0, victim.getHeight() + 0.25, 0);
            java.util.Random rnd = match.random();
            at.add((rnd.nextDouble() - 0.5) * 0.8, rnd.nextDouble() * 0.2, (rnd.nextDouble() - 0.5) * 0.8);
            String txt = crit ? "<#FFD23B><bold>✦ " + Text.num(damage) : "<#FF5A5A>" + Text.num(damage);
            TextDisplay d = victim.getWorld().spawn(at, TextDisplay.class, e -> {
                e.setPersistent(false);
                e.setVisibleByDefault(false);
                e.text(Text.mm(txt));
                e.setBillboard(Display.Billboard.CENTER);
                e.setShadowed(true);
                e.setSeeThrough(true);
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                float sc = crit ? 1.45f : 1.0f;
                e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(sc, sc, sc), new AxisAngle4f()));
                e.setTeleportDuration(16);
            });
            attacker.showEntity(match.plugin(), d);
            numbers.put(d, Bukkit.getCurrentTick());
            Bukkit.getScheduler().runTaskLater(match.plugin(), () -> {
                if (d.isValid()) d.teleport(d.getLocation().add(0, 0.9, 0));
            }, 2L);
        } catch (Throwable ignored) {}
    }

    private void tickNumbers() {
        int now = Bukkit.getCurrentTick();
        for (Iterator<Map.Entry<TextDisplay, Integer>> it = numbers.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<TextDisplay, Integer> e = it.next();
            TextDisplay d = e.getKey();
            if (!d.isValid() || now - e.getValue() > 20) {
                d.remove();
                it.remove();
            }
        }
    }

    public void cleanup() {
        for (TextDisplay d : numbers.keySet()) d.remove();
        numbers.clear();
        lastBar.clear();
        lastBarTick.clear();
        wasCooling.clear();
    }

    public void forget(Player p) {
        lastBar.remove(p.getUniqueId());
        lastBarTick.remove(p.getUniqueId());
    }
}
