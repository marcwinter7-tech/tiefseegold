package de.marc.arena.game.draft;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.Rarity;
import de.marc.arena.game.GameConfig;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.pack.PackService;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Draft-Runden: Karten würfeln (Seltenheits-Tabelle), Reroll, Auswahl, Auto-Wahl, Effekte. */
public final class DraftService {

    private final Match match;
    private final MutationRegistry registry;
    private final GameConfig cfg;
    private final Random random;
    private int currentNumber;

    public DraftService(Match match, MutationRegistry registry, GameConfig cfg, Random random) {
        this.match = match;
        this.registry = registry;
        this.cfg = cfg;
        this.random = random;
    }

    public int currentNumber() { return currentNumber; }

    /** Startet einen Draft für alle Spieler, deren Seite noch lebt. */
    public void start(int number) {
        currentNumber = number;
        if (registry.size() == 0) {
            match.broadcast("<red>Keine Mutationen registriert – Draft übersprungen.");
            return;
        }
        for (ArenaPlayer ap : match.activePlayers()) {
            DraftOffer offer = new DraftOffer(number, cfg.freeRerolls);
            roll(ap, offer);
            ap.setDraft(offer.cards().isEmpty() ? null : offer);
        }
        for (ArenaPlayer ap : match.activePlayers()) {
            Player p = ap.player();
            if (p == null || ap.draft() == null) continue;
            p.showTitle(Title.title(Text.mm("<gradient:#ffd36b:#ff6bd5><bold>DRAFT!</bold></gradient>"),
                    Text.mm("<gray>Wähle eine Mutation <dark_gray>(" + number + "/" + cfg.draftRounds.size() + ")"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1800), Duration.ofMillis(400))));
            p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f);
            final ArenaPlayer fap = ap;
            match.plugin().getServer().getScheduler().runTaskLater(match.plugin(), () -> {
                Player pp = fap.player();
                if (pp != null && pending(fap)) open(fap, pp);
            }, 25L);
        }
    }

    /** Admin: Draft sofort erzwingen (forced = feste Seltenheit oder null für die Tabelle). */
    public boolean force(ArenaPlayer ap, Player player, Rarity forced) {
        if (registry.size() == 0) return false;
        int number = Math.max(1, Math.min(6, ap.mutations().size() + 1));
        DraftOffer offer = new DraftOffer(number, cfg.freeRerolls);
        offer.setForced(forced);
        roll(ap, offer);
        if (offer.cards().isEmpty()) return false;
        ap.setDraft(offer);
        if (player != null) open(ap, player);
        return true;
    }

    public boolean pending(ArenaPlayer ap) { return ap.draft() != null && !ap.draft().chosen() && !ap.draft().cards().isEmpty(); }

    public boolean allChosen() {
        for (ArenaPlayer ap : match.activePlayers()) if (pending(ap) && ap.isOnline()) return false;
        return true;
    }

    public void open(ArenaPlayer ap, Player player) {
        if (!pending(ap)) {
            player.sendMessage(Text.msg("<gray>Gerade ist kein Draft für dich offen."));
            return;
        }
        if (PackService.active(player)) {
            new PackDraftMenu(player, ap, this, match).open();
            return;
        }
        new DraftMenu(player, ap, this, match).open();
        boolean shiny = false;
        for (Mutation m : ap.draft().cards()) if (m.rarity().ordinal() >= Rarity.LEGENDARY.ordinal()) shiny = true;
        if (shiny) player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.6f);
    }

    private void roll(ArenaPlayer ap, DraftOffer offer) {
        offer.cards().clear();
        Set<String> exclude = new HashSet<>(ap.mutationIds());
        Set<String> withSeen = new HashSet<>(exclude);
        withSeen.addAll(offer.seen());
        int[] weights = cfg.draftWeights(offer.number());
        // Admin: eine bestimmte Karte in der Mitte, daneben zwei normale
        Mutation fixed = offer.forcedCard() == null ? null : registry.prototype(offer.forcedCard());
        boolean specialDrawn = fixed != null;
        // erzwungen Mythisch oder Sonderziehung: genau eine solche Karte, die anderen beiden normal
        boolean forcedOne = offer.forced() != null && (offer.forced().special() || offer.forced() == Rarity.MYTHIC);
        boolean forcedUsed = false;
        for (int i = 0; i < 3; i++) {
            if (fixed != null && i == 1) {
                offer.cards().add(fixed);
                withSeen.add(fixed.id());
                exclude.add(fixed.id());
                continue;
            }
            Rarity rarity = offer.forced() != null ? offer.forced() : rollRarity(weights);
            if (forcedOne) {
                rarity = forcedUsed ? rollRarity(weights) : offer.forced();
                if (rarity == Rarity.MYTHIC && forcedUsed) rarity = Rarity.LEGENDARY;
                forcedUsed = true;
            }
            if (fixed != null && rarity == Rarity.MYTHIC) rarity = Rarity.LEGENDARY;   // nur eine große Animation
            // Sonderziehungen: höchstens eine pro Angebot
            if (offer.forced() == null && !specialDrawn) {
                Rarity special = rollSpecial(ap, offer.number());
                if (special != null) rarity = special;
            }
            if (rarity.special()) {
                Set<String> not = withSeen;
                if (rarity == Rarity.DIVINE) {
                    not = new HashSet<>(withSeen);
                    not.addAll(takenDivine(ap));
                }
                Mutation sm = registry.roll(rarity, match.mode(), not, random, weight(ap));
                if (sm != null) {
                    specialDrawn = true;
                    take(ap, offer, sm, exclude, withSeen);
                    continue;
                }
                rarity = rollRarity(weights);
            }
            Mutation m = rollWithFallback(ap, rarity, withSeen);
            if (m == null) m = rollWithFallback(ap, rarity, exclude); // falls alles schon gesehen wurde
            if (m == null) break;
            take(ap, offer, m, exclude, withSeen);
        }
        centerShowpiece(offer.cards());
        memory().save();
    }

    private void take(ArenaPlayer ap, DraftOffer offer, Mutation m, Set<String> exclude, Set<String> withSeen) {
        offer.cards().add(m);
        exclude.add(m.id());
        withSeen.add(m.id());
        offer.seen().add(m.id());
        if (offer.forced() == null && offer.forcedCard() == null) memory().remember(ap.uuid(), m.id());
    }

    private DraftMemory memory() { return DraftMemory.get((org.bukkit.plugin.java.JavaPlugin) match.plugin()); }

    /** Eine Sonderziehung pro Karte: Secret, Göttlich, Verflucht, Glitch, Evolution (oder null = normale Tabelle). */
    private Rarity rollSpecial(ArenaPlayer ap, int draft) {
        double roll = random.nextDouble();
        if (draft >= cfg.secretFromDraft && !ap.hasSecret() && (roll -= cfg.secretChance) < 0) return Rarity.SECRET;
        if (draft >= cfg.divineFromDraft && (roll -= cfg.divineChance) < 0) return Rarity.DIVINE;
        if (draft >= cfg.cursedFromDraft && (roll -= cfg.cursedChance) < 0) return Rarity.CURSED;
        if ((roll -= cfg.glitchChance) < 0) return Rarity.GLITCH;
        if (draft <= cfg.evolutionUntilDraft && roll - cfg.evolutionChance < 0) return Rarity.EVOLUTION;
        return null;
    }

    /** Göttliche Karten, die in diesem Match schon jemand hat oder gerade angeboten bekommt. */
    private Set<String> takenDivine(ArenaPlayer self) {
        Set<String> taken = new HashSet<>();
        for (ArenaPlayer o : match.players()) {
            for (Mutation m : o.mutations()) if (m.rarity() == Rarity.DIVINE) taken.add(m.id());
            if (o != self && o.draft() != null && !o.draft().chosen())
                for (Mutation m : o.draft().cards()) if (m.rarity() == Rarity.DIVINE) taken.add(m.id());
        }
        return taken;
    }

    /** Abwechslung: kürzlich gesehene Karten und solche, die Mitspieler in diesem Match schon haben, kommen viel seltener. */
    private java.util.function.ToDoubleFunction<Mutation> weight(ArenaPlayer ap) {
        Set<String> others = new HashSet<>();
        for (ArenaPlayer o : match.players()) {
            if (o == ap) continue;
            others.addAll(o.mutationIds());
            if (o.draft() != null) for (Mutation m : o.draft().cards()) others.add(m.id());
        }
        DraftMemory mem = memory();
        return m -> mem.weight(ap.uuid(), m.id()) * (others.contains(m.id()) ? 0.15 : 1);
    }

    /** Admin: genau diese Karte ziehen, mit ihrer Aufdeck-Animation (auch wenn der Spieler sie schon hat). */
    public boolean forceCard(ArenaPlayer ap, Player player, String id) {
        if (registry.prototype(id) == null) return false;
        DraftOffer offer = new DraftOffer(Math.max(1, Math.min(6, ap.mutations().size() + 1)), 0);
        offer.setForcedCard(id);
        roll(ap, offer);
        ap.setDraft(offer);
        if (player != null) open(ap, player);
        return true;
    }

    /** Rang der großen Aufdeck-Animation, sonst 0. */
    public static int showRank(Rarity r) {
        return switch (r) {
            case SECRET -> 6;
            case DIVINE -> 5;
            case GLITCH -> 4;
            case EVOLUTION -> 3;
            case MYTHIC -> 2;
            case CURSED -> 1;
            default -> 0;
        };
    }

    /** Mythisch und alle Sonderkarten liegen immer in der Mitte (die Mitte wird zuletzt aufgedeckt). */
    static void centerShowpiece(List<Mutation> cards) {
        if (cards.size() < 2) return;
        int best = -1;
        for (int i = 0; i < cards.size(); i++) {
            int r = showRank(cards.get(i).rarity());
            if (r > 0 && (best < 0 || r > showRank(cards.get(best).rarity()))) best = i;
        }
        if (best >= 0 && best != 1) java.util.Collections.swap(cards, best, 1);
    }

    private Rarity rollRarity(int[] weights) {
        int sum = 0;
        for (int w : weights) sum += w;
        if (sum <= 0) return Rarity.COMMON;
        int r = random.nextInt(sum);
        for (int i = 0; i < weights.length; i++) {
            r -= weights[i];
            if (r < 0) return Rarity.STANDARD[Math.min(i, Rarity.STANDARD.length - 1)];
        }
        return Rarity.COMMON;
    }

    /** Gewünschte Seltenheit, sonst die nächstgelegene (erst niedriger, dann höher). */
    private Mutation rollWithFallback(ArenaPlayer ap, Rarity rarity, Set<String> exclude) {
        Rarity[] all = Rarity.STANDARD;
        int base = rarity.ordinal();
        for (int d = 0; d < all.length; d++) {
            int[] tries = d == 0 ? new int[]{base} : new int[]{base - d, base + d};
            for (int idx : tries) {
                if (idx < 0 || idx >= all.length) continue;
                Mutation m = registry.roll(all[idx], match.mode(), exclude, random, weight(ap));
                if (m != null) return m;
            }
        }
        return null;
    }

    /** Neue drei Karten: erst freier Reroll, dann Token. */
    public void reroll(ArenaPlayer ap, Player player) {
        DraftOffer offer = ap.draft();
        if (offer == null || offer.chosen()) return;
        if (offer.freeRerolls() > 0) {
            offer.useFreeReroll();
        } else if (ap.rerollTokens() > 0) {
            ap.setRerollTokens(ap.rerollTokens() - 1);
            offer.countReroll();
        } else {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            player.sendActionBar(Text.mm("<red>Kein Reroll mehr – kaufe ein Reroll-Token im Shop."));
            return;
        }
        roll(ap, offer);
        offer.setRevealed(false);
        if (!PackService.active(player)) {
            player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1f, 1f);
            player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 1.4f);
        }
        refreshPartners(ap);
    }

    public void choose(ArenaPlayer ap, Player player, int index) {
        DraftOffer offer = ap.draft();
        if (offer == null || offer.chosen() || index < 0 || index >= offer.cards().size()) return;
        Mutation proto = offer.cards().get(index);
        offer.choose(proto.id());
        // Admin-Vorschau einer Karte, die man schon hat: nur die Animation, keine zweite Karte
        Mutation m = ap.hasMutation(proto.id()) ? null : match.acquireMutation(ap, proto.id());
        if (offer.forcedCard() == null) unlock(ap, player, proto);
        if (player != null) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof DraftView view && !view.onChosen(index)) {
                player.closeInventory();
            }
            celebrate(ap, player, m != null ? m : proto);
            // Karten-Vorschau (Admin): danach zurück zur Kartenauswahl
            if (offer.forcedCard() != null) match.plugin().getServer().getScheduler().runTaskLater(match.plugin(), () -> {
                if (player.isOnline() && match.isSandbox() && !match.finished()
                        && player.getOpenInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING)
                    de.marc.arena.game.ui.CatalogMenu.openDraw(player, match.manager());
            }, 60L);
        }
        refreshPartners(ap);
        match.onDraftChoice(ap);
    }

    /** Gezogene Mutation in die Sammlung des Spielers aufnehmen (Museum unter der Lobby). */
    private void unlock(ArenaPlayer ap, Player player, Mutation proto) {
        if (match.isSandbox()) return;
        var col = match.manager().collection();
        if (col == null || !col.add(ap.uuid(), proto.id())) return;
        if (player != null) {
            var msg = Text.mm("<gradient:#C58BFF:#4DFFF3>✦ Neu im Museum:</gradient> " + Text.color(proto.rarity())
                    + proto.name() + " <dark_gray>(" + col.count(ap.uuid()) + "/" + match.manager().registry().all().size() + ")");
            de.marc.arena.game.util.Chat.send(player, Text.msg("<gradient:#C58BFF:#4DFFF3>Neu im Museum:</gradient> " + Text.color(proto.rarity())
                    + proto.name() + " <dark_gray>(" + col.count(ap.uuid()) + "/" + match.manager().registry().all().size() + ")"));
            // über der Hotbar, sobald das Draft-Menü zu ist (der Chat ist im Match stumm)
            match.plugin().getServer().getScheduler().runTaskLater(match.plugin(), () -> {
                if (!player.isOnline()) return;
                ap.setActionBarMessage(msg);
                ap.setActionBarLockUntil(org.bukkit.Bukkit.getCurrentTick() + 90);
                player.sendActionBar(msg);
            }, 34L);
            var museum = match.manager().museum();
            if (museum != null) museum.refresh(player);
        }
    }

    /** Wer bis zum Ende nicht gewählt hat, bekommt eine zufällige der drei Karten. */
    public void autoChooseAll() {
        for (ArenaPlayer ap : new ArrayList<>(match.activePlayers())) {
            if (!pending(ap)) continue;
            int idx = random.nextInt(ap.draft().cards().size());
            Player p = ap.player();
            if (p != null) de.marc.arena.game.util.Chat.send(p, Text.msg("<yellow>Zeit abgelaufen – zufällige Wahl."));
            choose(ap, p, idx);
        }
    }

    private void refreshPartners(ArenaPlayer ap) {
        for (ArenaPlayer other : match.activePlayers()) {
            Player p = other.player();
            if (p == null) continue;
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof DraftView menu
                    && (other == ap || other.side() == ap.side())) {
                if (pending(other)) menu.refresh(); else if (!menu.closing()) p.closeInventory();
            }
        }
    }

    /** Drehende Strahlen der Vollbild-Einblendung: Title-Bild alle 3 Ticks auf die nächste Drehstufe (_a … _d). */
    private void animateRays(Player p, int tier) {
        var g = PackService.glyphs();
        String[] frames = {"_a", "_b", "_c", "_d"};
        if (!g.has("title_rays_" + tier + "_b")) return;
        final int[] step = {0};
        match.plugin().getServer().getScheduler().runTaskTimer(match.plugin(), task -> {
            step[0]++;
            if (!p.isOnline() || step[0] > 20 || match.phase() != de.marc.arena.game.match.Phase.PREPARATION) { task.cancel(); return; }
            var gl = g.glyph("title_rays_" + tier + frames[step[0] % 4]);
            if (gl != null) p.sendTitlePart(net.kyori.adventure.title.TitlePart.TITLE, de.marc.arena.game.pack.PackItems.glyphs(gl.chars()));
        }, 3L, 3L);
    }

    /** Secret: Blitzschlag (nur Effekt), Prisma-Säule aus Partikeln, Regenbogen-Feuerwerk – für alle sichtbar. */
    private void secretSpectacle(Player player) {
        Location base = player.getLocation();
        player.getWorld().strikeLightningEffect(base);
        int[] cols = {0xFF6BD5, 0xFFE14D, 0x7CFF8A, 0x4DFFF3, 0x8B7BFF};
        final int[] step = {0};
        match.plugin().getServer().getScheduler().runTaskTimer(match.plugin(), task -> {
            step[0]++;
            if (step[0] > 40 || !player.isOnline()) { task.cancel(); return; }
            Location l = player.getLocation();
            for (int i = 0; i < 5; i++) {
                double a = step[0] * 0.35 + i * Math.PI * 2 / 5;
                for (int h = 0; h < 6; h++)
                    player.getWorld().spawnParticle(Particle.DUST, l.clone().add(Math.cos(a + h * 0.3) * 1.2, 0.3 + h * 0.6 + (step[0] % 10) * 0.05, Math.sin(a + h * 0.3) * 1.2),
                            1, 0, 0, 0, 0, new Particle.DustOptions(Color.fromRGB(cols[i]), 1.6f));
            }
            if (step[0] % 8 == 0) {
                player.getWorld().spawnParticle(Particle.END_ROD, l.clone().add(0, 1, 0), 30, 0.3, 3, 0.3, 0.05);
                try {
                    Firework fw = player.getWorld().spawn(l.clone().add(0, 2.5, 0), Firework.class, f -> {
                        FireworkMeta meta = f.getFireworkMeta();
                        meta.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.STAR)
                                .withColor(Color.fromRGB(cols[step[0] / 8 % 5]), Color.fromRGB(cols[(step[0] / 8 + 2) % 5]))
                                .withFade(Color.WHITE).flicker(true).trail(true).build());
                        meta.setPower(0);
                        f.setFireworkMeta(meta);
                    });
                    fw.detonate();
                } catch (Exception ignored) {}
            }
        }, 1L, 2L);
        for (ArenaPlayer other : match.players()) {
            Player p = other.player();
            if (p == null) continue;
            if (PackService.active(p)) PackService.sound(p, "draft.secret.boom", 0.8f, 1f);
            else p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.6f);
        }
    }

    /**
     * Sonderkarten für alle sichtbar machen: oben als Leiste (bleibt auch über offenen Menüs sichtbar)
     * und als Chat-Zeile, deren Beschreibung beim Darüberfahren erscheint – auch wenn Match-Chat aus ist.
     */
    private void announceSpecial(ArenaPlayer ap, Mutation m, String label) {
        Rarity r = m.rarity();
        String c = Text.color(r);
        String word = "eine " + Text.kind(r, "Karte");
        // Die anderen sehen nur DASS – welche Karte es ist, bleibt geheim. Der Zieher sieht seinen Kartennamen.
        net.kyori.adventure.text.Component lineOthers = Text.msg(label + " " + ap.side().color().tag() + ap.name() + " <gray>hat " + c + word + " <gray>gezogen!");
        net.kyori.adventure.text.Component lineSelf = Text.msg(label + " <gray>Du hast " + c + "<bold>" + m.name() + "</bold> <gray>gezogen.");
        net.kyori.adventure.bossbar.BossBar.Color col = switch (r) {
            case SECRET -> net.kyori.adventure.bossbar.BossBar.Color.BLUE;
            case CURSED, EVOLUTION -> net.kyori.adventure.bossbar.BossBar.Color.GREEN;
            case DIVINE -> net.kyori.adventure.bossbar.BossBar.Color.YELLOW;
            case GLITCH -> net.kyori.adventure.bossbar.BossBar.Color.PINK;
            default -> net.kyori.adventure.bossbar.BossBar.Color.RED;
        };
        net.kyori.adventure.bossbar.BossBar bar = net.kyori.adventure.bossbar.BossBar.bossBar(
                Text.mm(label + " <white>" + ap.name() + " <gray>hat " + c + word + " <gray>gezogen!"), 1f, col,
                net.kyori.adventure.bossbar.BossBar.Overlay.PROGRESS);
        net.kyori.adventure.bossbar.BossBar barSelf = net.kyori.adventure.bossbar.BossBar.bossBar(
                Text.mm(label + " <gray>Du hast " + c + "<bold>" + m.name() + "</bold> <gray>gezogen"), 1f, col,
                net.kyori.adventure.bossbar.BossBar.Overlay.PROGRESS);
        List<Player> shown = new ArrayList<>();
        Player self = ap.player();
        for (ArenaPlayer other : match.players()) {
            Player p = other.player();
            if (p == null) continue;
            p.sendMessage(other == ap ? lineSelf : lineOthers);
            p.showBossBar(other == ap ? barSelf : bar);
            shown.add(p);
        }
        org.bukkit.plugin.Plugin plugin = org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(DraftService.class);
        int total = r == Rarity.SECRET ? 200 : 160;
        int[] t = {0};
        org.bukkit.Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            t[0] += 5;
            bar.progress(Math.max(0f, 1f - t[0] / (float) total));
            barSelf.progress(bar.progress());
            if (t[0] >= total) {
                for (Player p : shown) { p.hideBossBar(bar); p.hideBossBar(barSelf); }
                task.cancel();
            }
        }, 5L, 5L);
    }

    /** Erster Satz der Beschreibung, gekürzt für die Leiste. */
    private static String shortDesc(Mutation m) {
        String d = m.description().replaceAll("<[^>]+>", "");
        int dot = d.indexOf(". ");
        if (dot > 0) d = d.substring(0, dot + 1);
        return d.length() > 70 ? d.substring(0, 67).trim() + " …" : d;
    }

    private void celebrate(ArenaPlayer ap, Player player, Mutation m) {
        Rarity r = m.rarity();
        String c = Text.color(r);
        Location loc = player.getLocation().add(0, 1, 0);
        boolean pack = PackService.active(player);
        de.marc.arena.game.util.Chat.send(player, Text.msg("Du hast " + c + "<bold>" + m.name() + "</bold> <gray>(" + c + r.displayName() + "<gray>) gezogen."));
        for (ArenaPlayer ally : ap.side().members()) {
            Player p = ally.player();
            if (p != null && ally != ap) de.marc.arena.game.util.Chat.send(p, Text.msg(ap.name() + " hat " + c + m.name() + " <gray>gezogen."));
        }
        if (!pack) player.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f + r.ordinal() * 0.08f);
        else if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof PackDraftMenu)) PackService.sound(player, r.ordinal() >= 4 ? "draft.pick." + r.ordinal() : "draft.pick", 1f, 1f);
        player.getWorld().spawnParticle(Particle.ENCHANT, loc, 40 + r.ordinal() * 20, 0.6, 0.8, 0.6, 1);
        if (r == Rarity.EPIC) {
            player.getWorld().spawnParticle(Particle.WITCH, loc, 40, 0.5, 0.8, 0.5, 0.05);
            if (!pack) player.playSound(loc, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 0.7f);
        }
        if (r.ordinal() >= Rarity.LEGENDARY.ordinal()) {
            boolean mythic = r == Rarity.MYTHIC;
            boolean cursed = r == Rarity.CURSED;
            boolean secret = r == Rarity.SECRET;
            boolean divine = r == Rarity.DIVINE;
            boolean big = secret || divine;
            String label = Text.styled(r, "<bold>" + Text.badge(r) + "</bold>");
            String nameStyled = Text.styled(r, "<bold>" + m.name() + "</bold>");
            String rarityWord = Text.kind(r, "Mutation");
            boolean hidden = r.ordinal() >= Rarity.MYTHIC.ordinal();   // Sonderkarten: andere erfahren nur die Seltenheit
            if (!hidden) match.broadcast(label + " " + ap.side().color().tag() + ap.name() + " <gray>hat eine " + rarityWord + " gezogen: " + c + "<bold>" + m.name() + "</bold><gray>!");
            if (hidden) announceSpecial(ap, m, label);
            String rays = PackService.glyphs().has("title_rays_" + r.ordinal()) ? PackService.glyphs().glyph("title_rays_" + r.ordinal()).chars() : null;
            boolean inPrep = match.phase() == de.marc.arena.game.match.Phase.PREPARATION;
            for (ArenaPlayer other : match.players()) {
                Player p = other.player();
                if (p == null || !inPrep) continue;   // nicht mitten in den Runden-Start einblenden
                String sub = other == ap ? "deine " + rarityWord + "!" : ap.name() + " hat eine " + rarityWord + " gezogen!";
                if (PackService.active(p) && rays != null) {
                    // Vollbild-Einblendung: Strahlen als Title-Glyph, Name groß in Seltenheitsfarbe
                    p.showTitle(Title.title(de.marc.arena.game.pack.PackItems.glyphs(rays),
                            Text.mm((other == ap || !hidden ? nameStyled + " <gray>· " : "") + sub),
                            Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(big ? 4200 : 2800), Duration.ofMillis(big ? 900 : 450))));
                    if (other != ap) PackService.sound(p, "draft.reveal." + r.ordinal(), 0.9f, 1f);
                    animateRays(p, r.ordinal());
                } else {
                    if (other == ap) p.showTitle(Title.title(Text.mm(label), Text.mm(c + m.name()),
                            Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2500), Duration.ofMillis(600))));
                    p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, mythic || secret ? 0.7f : 1f);
                    if (mythic || secret) p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.2f);
                    if (cursed) p.playSound(p.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 0.7f, 0.7f);
                }
            }
            if (secret) secretSpectacle(player);
            if (divine) {
                player.getWorld().strikeLightningEffect(player.getLocation());
                for (int h = 0; h < 30; h++) player.getWorld().spawnParticle(Particle.END_ROD, loc.clone().add(0, h * 0.4, 0), 3, 0.25, 0.1, 0.25, 0.01);
            }
            if (r == Rarity.GLITCH) {
                player.getWorld().spawnParticle(Particle.DUST, loc, 70, 0.9, 1.1, 0.9, 0, new Particle.DustOptions(Color.fromRGB(0x35F2FF), 1.5f));
                player.getWorld().spawnParticle(Particle.DUST, loc, 70, 0.9, 1.1, 0.9, 0, new Particle.DustOptions(Color.fromRGB(0xFF3EC8), 1.5f));
                player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, loc, 40, 0.8, 1, 0.8, 0.2);
                return;
            }
            if (r == Rarity.EVOLUTION) {
                player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc, 60, 0.9, 1.1, 0.9, 0);
                player.getWorld().spawnParticle(Particle.CHERRY_LEAVES, loc.clone().add(0, 1.4, 0), 40, 1, 0.4, 1, 0);
                return;
            }
            if (cursed) {
                player.getWorld().spawnParticle(Particle.SOUL, loc, 60, 0.6, 1.0, 0.6, 0.04);
                player.getWorld().spawnParticle(Particle.DUST, loc, 120, 0.8, 1.2, 0.8, 0, new Particle.DustOptions(Color.fromRGB(0x8BFF3A), 1.4f));
                player.getWorld().spawnParticle(Particle.SQUID_INK, loc, 40, 0.5, 0.8, 0.5, 0.02);
                return;
            }
            player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 120, 0.6, 1, 0.6, 0.5);
            if (mythic) {
                player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 80, 0.8, 1.2, 0.8, 0.05);
                player.getWorld().spawnParticle(Particle.END_ROD, loc, 60, 0.4, 1.5, 0.4, 0.15);
            }
            try {
                Firework fw = player.getWorld().spawn(player.getLocation().add(0, 1.5, 0), Firework.class, f -> {
                    FireworkMeta meta = f.getFireworkMeta();
                    meta.addEffect(FireworkEffect.builder().with(mythic ? FireworkEffect.Type.STAR : FireworkEffect.Type.BALL_LARGE)
                            .withColor(mythic ? Color.fromRGB(0xFF2D55) : Color.ORANGE, mythic ? Color.PURPLE : Color.YELLOW)
                            .withFade(Color.WHITE).flicker(true).trail(true).build());
                    meta.setPower(0);
                    f.setFireworkMeta(meta);
                });
                fw.detonate();
            } catch (Exception ignored) {}
        }
    }
}
