package de.marc.arena.game.match;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaInstance;
import de.marc.arena.api.ArenaMode;
import de.marc.arena.api.ArenaService;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.Rarity;
import de.marc.arena.api.StatType;
import de.marc.arena.game.GameConfig;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.combat.OldPvp;
import de.marc.arena.game.combat.StatApplier;
import de.marc.arena.game.draft.DraftMenu;
import de.marc.arena.game.draft.DraftService;
import de.marc.arena.game.mutation.AbilityService;
import de.marc.arena.game.mutation.MutationHost;
import de.marc.arena.game.shop.LoadoutBuilder;
import de.marc.arena.game.shop.ShopService;
import de.marc.arena.game.ui.BossBarView;
import de.marc.arena.game.ui.LobbyItems;
import de.marc.arena.game.ui.Menu;
import de.marc.arena.game.ui.ScoreboardView;
import de.marc.arena.game.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Ein laufendes Match: Zustandsmaschine Vorbereitung → Ankündigung → Kampf → Rundenende → … → Matchende.
 * Kampf-Details (Ausscheiden, Kills, Gold) liegen in {@link CombatTracker}, die API für Mutationen in
 * {@link MatchContext}.
 */
public final class Match {

    private final GameManager manager;
    private final JavaPlugin plugin;
    private final GameConfig cfg;
    private final ArenaService arenas;
    private final MutationRegistry registry;
    private final ArenaMode mode;
    private final boolean sandbox;
    private final Random random = new Random();

    private final Map<UUID, ArenaPlayer> players = new LinkedHashMap<>();
    private final List<Side> sides = new ArrayList<>();

    private final MatchContext ctx;
    private final MutationHost hooks;
    private final AbilityService abilities;
    private final DraftService draft;
    private final ShopService shop;
    private final LoadoutBuilder loadouts;
    private final RoundResources resources;
    private final CombatTracker tracker;
    private final ScoreboardView board;
    private final BossBarView bossbar;
    private final de.marc.arena.game.ui.HudView hud;
    private final Pairings pairings;
    private final TrainingManager training;
    private boolean trainingMatch;

    private Phase phase;
    private int phaseTicks, phaseTotal;
    private int round;
    private int combatTick;
    private long ticks;
    private List<Bout> bouts = List.of();
    private final Map<Bout, Side> lastStanding = new HashMap<>();
    private final List<GoldPile> goldPiles = new ArrayList<>();
    private ArenaInfo arena;
    private int generation;
    private int pendingPrepares;
    private boolean prepareFailed;
    private int waitingTicks;
    private int emptyTicks;
    private final Set<UUID> frozen = new HashSet<>();
    private final Cinema cinema = new Cinema(this);
    private BukkitTask ticker;
    private boolean finished;
    private Side matchWinner;

    private Match(GameManager manager, ArenaMode mode, boolean sandbox) {
        this.manager = manager;
        this.plugin = manager.plugin();
        this.cfg = manager.config();
        this.arenas = manager.arenas();
        this.registry = manager.registry();
        this.mode = mode;
        this.sandbox = sandbox;
        this.resources = new RoundResources(plugin);
        this.ctx = new MatchContext(this);
        this.hooks = new MutationHost(plugin, registry, ctx);
        this.abilities = new AbilityService(this);
        this.draft = new DraftService(this, registry, cfg, random);
        this.shop = new ShopService(this, manager.catalog(), cfg);
        this.loadouts = new LoadoutBuilder(manager.catalog(), cfg.attackSpeed);
        this.tracker = new CombatTracker(this);
        this.board = new ScoreboardView(this);
        this.bossbar = new BossBarView(this);
        this.hud = new de.marc.arena.game.ui.HudView(this);
        this.pairings = new Pairings(random);
        this.training = new TrainingManager(this);
        this.phase = sandbox ? Phase.SANDBOX : Phase.PREPARATION;
    }

    /** Neues Match. teams: eine Liste pro Seite (FFA: je ein Spieler). */
    public static Match create(GameManager manager, ArenaMode mode, List<List<Player>> teams) {
        Match m = new Match(manager, mode, false);
        Side.Color[] colors = Side.Color.values();
        int idx = 0;
        for (List<Player> team : teams) {
            if (team.isEmpty()) continue;
            Side side = new Side(idx, colors[Math.min(idx, colors.length - 1)], mode == ArenaMode.DUO, m.cfg.lives(mode, false));
            for (Player p : team) {
                ArenaPlayer ap = new ArenaPlayer(p);
                ap.setSide(side);
                side.members().add(ap);
                m.players.put(p.getUniqueId(), ap);
            }
            m.sides.add(side);
            idx++;
        }
        return m;
    }

    /**
     * Solo-Training: Menschen gegen KI-Seiten aus Trainingsgegnern.
     * DUO: eine Seite Menschen (Team Rot) gegen "Trainingsgegner" (Team Blau).
     * FFA: jeder Mensch eine eigene Seite, aufgefüllt mit KI-Seiten auf 3 Seiten (Dreier-Kampf).
     */
    public static Match createSolo(GameManager manager, ArenaMode mode, List<Player> humans) {
        Match m = new Match(manager, mode, false);
        m.trainingMatch = true;
        Side.Color[] colors = Side.Color.values();
        if (mode == ArenaMode.DUO) {
            Side human = new Side(0, Side.Color.RED, true, m.cfg.startLives);
            for (Player p : humans) {
                ArenaPlayer ap = new ArenaPlayer(p);
                ap.setSide(human);
                human.members().add(ap);
                m.players.put(p.getUniqueId(), ap);
            }
            m.sides.add(human);
            Side ai = new Side(1, Side.Color.BLUE, true, m.cfg.startLives);
            ai.setAi("Trainingsgegner");
            m.sides.add(ai);
        } else {
            int idx = 0;
            for (Player p : humans) {
                if (idx >= 3) break;
                Side s = new Side(idx, colors[idx], false, m.cfg.startLives);
                ArenaPlayer ap = new ArenaPlayer(p);
                ap.setSide(s);
                s.members().add(ap);
                m.players.put(p.getUniqueId(), ap);
                m.sides.add(s);
                idx++;
            }
            while (m.sides.size() < 3) {
                Side ai = new Side(idx, colors[idx], false, m.cfg.startLives);
                ai.setAi("KI " + colors[idx].german);
                m.sides.add(ai);
                idx++;
            }
        }
        return m;
    }

    /** Testmodus ohne Rundenablauf (für /arena give außerhalb eines Matches). */
    public static Match sandbox(GameManager manager) {
        return new Match(manager, ArenaMode.FFA, true);
    }

    // ------------------------------------------------------------------ Zugriff

    public GameManager manager() { return manager; }
    public JavaPlugin plugin() { return plugin; }
    public GameConfig config() { return cfg; }
    public ArenaService arenas() { return arenas; }
    public MutationRegistry registry() { return registry; }
    public ArenaMode mode() { return mode; }
    public boolean isSandbox() { return sandbox; }
    public Random random() { return random; }
    public MatchContext context() { return ctx; }
    public MutationHost hooks() { return hooks; }
    public AbilityService abilities() { return abilities; }
    public DraftService draft() { return draft; }
    public ShopService shop() { return shop; }
    public LoadoutBuilder loadouts() { return loadouts; }
    public RoundResources resources() { return resources; }
    public CombatTracker tracker() { return tracker; }
    public de.marc.arena.game.ui.HudView hud() { return hud; }
    public TrainingManager training() { return training; }
    public ScoreboardView board() { return board; }
    public boolean isTraining() { return trainingMatch; }

    /** Admin: Rundennummer setzen. */
    public void setRound(int round) { this.round = Math.max(1, round); }
    public Phase phase() { return phase; }
    public int round() { return Math.max(1, round); }
    public int combatTick() { return combatTick; }
    public List<Bout> bouts() { return bouts; }
    public List<Side> sides() { return sides; }
    public ArenaInfo arena() { return arena; }
    public Collection<ArenaPlayer> players() { return Collections.unmodifiableCollection(players.values()); }
    public ArenaPlayer player(UUID uuid) { return uuid == null ? null : players.get(uuid); }
    public ArenaPlayer player(Player p) { return p == null ? null : players.get(p.getUniqueId()); }
    public boolean isFrozen(Player p) { return frozen.contains(p.getUniqueId()); }
    void freezeForCeremony(UUID id, boolean on) { if (on) frozen.add(id); else frozen.remove(id); }
    int ticksNow() { return (int) ticks; }
    ArenaService arenasService() { return arenas; }
    /** Für die Siegerehrung: Text des letzten Kills ("Letzter Kill: A ⚔ B"). */
    public void noteLastKill(String plain) { cinema.noteKill(plain); }
    public boolean finished() { return finished; }

    /** Spieler, deren Seite noch Leben hat. */
    public List<ArenaPlayer> activePlayers() {
        List<ArenaPlayer> list = new ArrayList<>();
        for (ArenaPlayer ap : players.values()) if (ap.side() != null && !ap.side().eliminated()) list.add(ap);
        return list;
    }

    public int phaseSecondsLeft() {
        if (phase == Phase.COMBAT) return Math.max(0, cfg.combatLimitSeconds - combatTick / 20);
        return (int) Math.ceil(Math.max(0, phaseTicks) / 20.0);
    }

    public float phaseProgress() {
        if (phase == Phase.COMBAT) return clamp01(1f - combatTick / (cfg.combatLimitSeconds * 20f));
        return phaseTotal <= 0 ? 1f : clamp01(phaseTicks / (float) phaseTotal);
    }

    private static float clamp01(float f) { return Math.max(0f, Math.min(1f, f)); }

    public boolean isCombatPhase() { return phase == Phase.COMBAT || phase == Phase.SANDBOX; }

    /** Kämpft der Spieler gerade lebend? */
    public boolean isFighting(Player p) {
        if (p == null || finished) return false;
        ArenaPlayer ap = player(p);
        if (ap == null || !ap.aliveInRound() || p.isDead()) return false;
        if (sandbox) {
            GameMode gm = p.getGameMode();
            return (gm == GameMode.SURVIVAL || gm == GameMode.ADVENTURE) && !safeInLobby(p.getLocation());
        }
        return phase == Phase.COMBAT && ap.bout() != null && !ap.bout().ended();
    }

    public boolean isFighting(ArenaPlayer ap) {
        Player p = ap.player();
        return p != null && isFighting(p);
    }

    private boolean safeInLobby(Location loc) {
        try { return arenas.isInLobby(loc); } catch (Exception e) { return false; }
    }

    public void broadcast(String miniMessage) {
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p != null) de.marc.arena.game.util.Chat.send(p, Text.msg(miniMessage));
        }
    }

    /** Admin/Test: Ereignis oder Arena-Laune in der Arena des Spielers auslösen. */
    public String adminEvent(Player p, String id) {
        ArenaPlayer ap = player(p);
        if (ap == null || ap.bout() == null || ap.bout().instance() == null) return "<red>Du bist in keiner laufenden Arena.";
        if (id.equals("kopfgeld")) id = "kopfgeld:" + p.getUniqueId();
        String shown = id.startsWith("kopfgeld:") ? "kopfgeld" : id;
        return ap.bout().instance().triggerEvent(id) ? "<green>Ereignis <white>" + shown + " <green>startet gleich." : "<red>Unbekannt oder keine Runde aktiv: " + shown;
    }

    /** Admin/Test: Goldhaufen 4 Blöcke vor dem Spieler (mit Ankündigung). */
    public String adminGoldPile(Player p) {
        ArenaPlayer ap = player(p);
        if (ap == null || ap.bout() == null || phase != Phase.COMBAT) return "<red>Nur während eines Kampfes.";
        Location l = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(4));
        l.setY(Math.floor(l.getY()) + 1);
        for (int i = 0; i < 10 && l.clone().subtract(0, 1, 0).getBlock().isPassable(); i++) l.subtract(0, 1, 0);
        l.setX(Math.floor(l.getX()) + 0.5);
        l.setZ(Math.floor(l.getZ()) + 0.5);
        goldPiles.add(new GoldPile(ap.bout(), plugin, l, cfg.goldPile, cfg.goldPileMode, cfg.goldPileCaptureTicks));
        return "<gold>Goldhaufen erscheint in 5 s.";
    }

    /** Chat nur an Spieler ohne Resource Pack (die anderen sehen die Pack-Fassung, z. B. in der Siegerehrung). */
    void broadcastNoPack(String miniMessage) {
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p != null && !de.marc.arena.game.ui.Screen.pack(p)) de.marc.arena.game.util.Chat.send(p, Text.msg(miniMessage));
        }
    }

    public void showTitle(Player p, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        p.showTitle(Title.title(Text.mm(title), Text.mm(subtitle),
                Title.Times.times(Duration.ofMillis(fadeIn * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(fadeOut * 50L))));
    }

    private void soundAll(Sound sound, float volume, float pitch) {
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p != null) p.playSound(p.getLocation(), sound, volume, pitch);
        }
    }

    // ------------------------------------------------------------------ Start / Stopp

    public void start() {
        for (ArenaPlayer ap : players.values()) {
            ap.setGold(cfg.startGold);
            Player p = ap.player();
            if (p == null) continue;
            setupParticipant(ap, p);
        }
        ticker = plugin.getServer().getScheduler().runTaskTimer(plugin, this::safeTick, 1L, 1L);
        if (sandbox) return;
        StringBuilder sb = new StringBuilder();
        for (Side s : sides) {
            if (sb.length() > 0) sb.append(" <dark_gray>vs ");
            if (s.isTeam() && !s.isAi()) {
                List<String> names = new ArrayList<>();
                for (ArenaPlayer ap : s.members()) names.add(ap.name());
                sb.append(s.displayName()).append(" <gray>(").append(String.join(", ", names)).append(")");
            } else {
                sb.append(s.displayName());
            }
        }
        broadcast("<gradient:#ff5f6d:#ffc371><bold>MUTATIONSARENA</bold></gradient> <gray>– " + mode.displayName());
        broadcast(sb.toString());
        broadcast("<gray>Jede Seite hat <red>" + cfg.lives(mode, trainingMatch) + " ❤ Leben<gray>. Startgold: <gold>" + cfg.startGold + "<gray>.");
        soundAll(Sound.EVENT_RAID_HORN, 1f, 1f);
        round = 1;
        beginPreparation();
    }

    private void setupParticipant(ArenaPlayer ap, Player p) {
        hooks.rebind(ap, p);
        OldPvp.enable(p, cfg.attackSpeed, cfg.noDamageTicks);
        StatApplier.apply(p, ap.stats());
        board.attach(p);
        bossbar.show(p);
        if (de.marc.arena.game.pack.PackService.get() != null && manager.inArenaWorld(p)) de.marc.arena.game.pack.PackService.get().ensure(p);
        if (!sandbox) {
            PlayerStates.lobby(p, arenas, true);
            LobbyItems.give(p, ap, this);
        }
    }

    /** Fügt im Testmodus einen Spieler hinzu. */
    public ArenaPlayer addSandboxPlayer(Player p) {
        ArenaPlayer ap = players.get(p.getUniqueId());
        if (ap != null) return ap;
        ap = new ArenaPlayer(p);
        Side.Color[] colors = Side.Color.values();
        Side side = new Side(sides.size(), colors[sides.size() % colors.length], false, cfg.startLives);
        side.members().add(ap);
        ap.setSide(side);
        ap.setAliveInRound(true);
        sides.add(side);
        players.put(p.getUniqueId(), ap);
        setupParticipant(ap, p);
        return ap;
    }

    private void safeTick() {
        try {
            tick();
        } catch (Throwable t) {
            plugin.getLogger().log(Level.SEVERE, "Fehler im Match-Takt (Phase " + phase + ")", t);
        }
    }

    /** Bricht das Match ab (Befehl, Fehler, Plugin-Ende). */
    public void stop(String reason) {
        if (finished) return;
        if (reason != null) broadcast("<red>" + reason);
        cleanup();
    }

    private void cleanup() {
        try { cinema.cleanup(); } catch (Exception ignored) {}
        finished = true;
        intro = false;
        if (ticker != null) ticker.cancel();
        generation++;
        for (Bout b : bouts) if (b.instance() != null) b.instance().cancelIntro();
        for (Bout b : bouts) stopInstance(b);
        training.clearAll();
        resources.cleanup();
        clearGoldPiles();
        hud.cleanup();
        frozen.clear();
        for (ArenaPlayer ap : players.values()) {
            hooks.removeAll(ap);
            ap.stats().clear();
            Player p = ap.player();
            if (p == null) continue;
            closeMenu(p);
            StatApplier.clear(p);
            OldPvp.disable(p);
            board.detach(p);
            bossbar.hide(p);
            StatApplier.clearPluginModifiers(p);
            if (sandbox) {
                for (int i = 0; i < p.getInventory().getSize(); i++) {
                    if (AbilityService.isAbilityItem(p.getInventory().getItem(i))) p.getInventory().setItem(i, null);
                }
                if (p.getGameMode() != GameMode.SPECTATOR) PlayerStates.reset(p);
            } else if (p.getWorld().equals(safeWorld())) {
                PlayerStates.lobby(p, arenas, true);
                LobbyItems.giveIdle(p);
                hud.resetExperience(p);
            }
        }
        manager.onMatchFinished(this);
    }

    private org.bukkit.World safeWorld() {
        try { return arenas.world(); } catch (Exception e) { return null; }
    }

    private void stopInstance(Bout b) {
        ArenaInstance inst = b.instance();
        if (inst == null) return;
        try { inst.stopRound(); } catch (Exception e) { plugin.getLogger().log(Level.WARNING, "stopRound fehlgeschlagen", e); }
    }

    private static void closeMenu(Player p) {
        if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) p.closeInventory();
    }

    // ------------------------------------------------------------------ Takt

    private void tick() {
        if (finished) return;
        ticks++;
        switch (phase) {
            case PREPARATION -> tickPreparation();
            case WAITING -> tickWaiting();
            case ANNOUNCE -> tickAnnounce();
            case COMBAT -> tickCombat();
            case ROUND_END -> {
                try { cinema.roundEndTick(phaseTotal - phaseTicks); } catch (Exception e) { plugin.getLogger().log(Level.WARNING, "Rundenende", e); }
                if (--phaseTicks <= 0) afterRoundEnd();
            }
            case ENDED -> {
                try { cinema.matchTick(phaseTotal - phaseTicks); } catch (Exception e) { plugin.getLogger().log(Level.WARNING, "Siegerehrung", e); }
                if (--phaseTicks <= 0) cleanup();
            }
            case SANDBOX -> tickSandbox();
        }
        if (finished) return;
        if (ticks % 10 == 0) {
            board.update();
            bossbar.update();
        }
        if (ticks % 2 == 0) hud.tick(ticks);
        if (ticks % 20 == 0 && !sandbox) checkEmpty();
    }

    private void checkEmpty() {
        boolean anyone = false;
        for (ArenaPlayer ap : players.values()) if (ap.isOnline()) { anyone = true; break; }
        emptyTicks = anyone ? 0 : emptyTicks + 20;
        if (emptyTicks >= 20 * 60) stop("Match beendet – niemand mehr online.");
    }

    // ------------------------------------------------------------------ Vorbereitung

    private void beginPreparation() {
        phase = Phase.PREPARATION;
        int draftNo = cfg.draftNumber(round);
        phaseTotal = phaseTicks = (draftNo > 0 ? cfg.prepDraftSeconds : cfg.prepSeconds) * 20;
        frozen.clear();
        for (ArenaPlayer ap : players.values()) {
            ap.setReady(false);
            ap.setBout(null);
            ap.setAliveInRound(false);
            ap.setDraft(null);
            ap.clearCombatMemory();
            ap.clearHealBlock();
            ap.cooldowns().clear();
            Player p = ap.player();
            if (p != null) toLobby(ap, p);
        }
        planBouts();
        prepareArenas();
        if (finished) return;
        if (draftNo > 0) draft.start(draftNo);
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null) continue;
            LobbyItems.give(p, ap, this);
            if (ap.draft() == null) {
                showTitle(p, "<gold><bold>Runde " + round, ap.side().eliminated() ? "<gray>Du schaust zu" : ap.side() == resting ? "<aqua>Du setzt diese Runde aus <gray>– der Shop ist offen" : "<gray>Vorbereitung – der Shop ist offen", 5, 50, 10);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.2f);
            }
        }
        broadcast("<gold><bold>Runde " + round + "</bold> <gray>– Vorbereitung " + (cfg.waitForReady ? "<dark_gray>(<gray>klickt <green>Bereit</green>, wenn ihr fertig seid<dark_gray>)" : "(" + (phaseTotal / 20) + " s)")
                + (draftNo > 0 ? " <dark_gray>· <light_purple>Draft " + draftNo + "/" + cfg.draftRounds.size() : ""));
    }

    private void toLobby(ArenaPlayer ap, Player p) {
        closeMenu(p);
        PlayerStates.lobby(p, arenas, true);
        StatApplier.apply(p, ap.stats());
        p.setHealth(StatApplier.maxHealth(p));
        LobbyItems.give(p, ap, this);
    }

    private void planBouts() {
        List<Side> alive = new ArrayList<>();
        for (Side s : sides) if (!s.eliminated()) alive.add(s);
        lastStanding.clear();
        resting = null;
        if (mode == ArenaMode.FFA && alive.size() == 4) {
            int[] split = pairings.next();
            bouts = List.of(new Bout(0, List.of(alive.get(split[0]), alive.get(split[1]))),
                    new Bout(1, List.of(alive.get(split[2]), alive.get(split[3]))));
        } else {
            if (mode == ArenaMode.FFA && alive.size() == 3 && !trainingMatch && !sandbox) {
                resting = pickResting(alive);
                alive.remove(resting);
            }
            bouts = List.of(new Bout(0, alive));
        }
    }

    /** Zu dritt: wer diese Runde aussetzt und zuschaut (sonst null). */
    private Side resting;
    private final Map<Side, Integer> restCount = new HashMap<>();
    private Side lastResting;

    public Side resting() { return resting; }

    /**
     * Fair reihum: es setzt aus, wer bisher am seltensten ausgesetzt hat, nie zweimal hintereinander. So hat nach
     * je drei Runden jeder gegen jeden gekämpft und genau einmal zugeschaut.
     */
    private Side pickResting(List<Side> alive) {
        List<Side> order = new ArrayList<>(alive);
        Collections.shuffle(order, random);
        Side pick = null;
        for (Side s : order) {
            if (s == lastResting) continue;
            if (pick == null || restCount.getOrDefault(s, 0) < restCount.getOrDefault(pick, 0)) pick = s;
        }
        restCount.merge(pick, 1, Integer::sum);
        lastResting = pick;
        return pick;
    }

    /** Lebensverlust in der Runde. Zu dritt verliert nur einer statt zwei von vier – dafür 50 % mehr, damit das Match nicht länger dauert. */
    public int lossIn(int r) {
        int loss = cfg.lossBase + r / cfg.lossStep(mode, trainingMatch);
        return resting != null ? (int) Math.ceil(loss * 1.5) : loss;
    }

    private void prepareArenas() {
        int gen = ++generation;
        prepareFailed = false;
        ArenaInfo chosen;
        try {
            String forced = manager.admin().consumeForcedArena();
            ArenaInfo f = forced == null ? null : arenas.byId(forced);
            if (f == null) f = rollSpecial();
            if (f == null && startVote()) { pendingPrepares = 1; return; }
            chosen = f != null ? f : arenas.nextInRotation();
            lastSpecial = chosen.special();
            if (chosen.special()) usedSpecials.add(chosen.id());
            if (chosen.special()) plugin.getLogger().info("Special-Arena in Runde " + round + ": " + chosen.displayName() + (matchball() ? " (Matchball)" : ""));
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Keine Arena verfügbar", e);
            stop("Keine Arena verfügbar – Match abgebrochen.");
            return;
        }
        prepareWith(gen, chosen);
    }

    private final Set<String> usedSpecials = new HashSet<>();
    private boolean lastSpecial;

    /** Kann in dieser Runde eine kämpfende Seite ausscheiden? */
    private boolean matchball() {
        int loss = lossIn(round);
        for (Side s : sides) if (!s.eliminated() && s != resting && s.lives() <= loss) return true;
        return false;
    }

    /**
     * Special-Arena statt Wahl/Rotation: bei Matchball immer, sonst selten und zufällig (dann nie zwei hintereinander).
     * Eine Arena kommt erst wieder, wenn alle dran waren.
     */
    private ArenaInfo rollSpecial() {
        if (sandbox) return null;
        boolean sure = cfg.specialMatchball && matchball();
        if (!sure && (lastSpecial || random.nextDouble() >= cfg.specialChance)) return null;
        List<ArenaInfo> l = new ArrayList<>();
        for (ArenaInfo a : arenas.specials()) if (!usedSpecials.contains(a.id())) l.add(a);
        if (l.isEmpty() && sure) {
            for (ArenaInfo a : arenas.specials()) if (arena == null || !a.id().equals(arena.id())) l.add(a);
            usedSpecials.clear();
        }
        return l.isEmpty() ? null : l.get(random.nextInt(l.size()));
    }

    private void prepareWith(int gen, ArenaInfo chosen) {
        arena = chosen;
        pendingPrepares = bouts.size();
        for (Bout bout : bouts) {
            try {
                arenas.prepare(bout.slot(), arena, inst -> {
                    if (gen != generation || finished) return;
                    bout.setInstance(inst);
                    pendingPrepares--;
                });
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "Arena " + arena.id() + " konnte nicht vorbereitet werden", e);
                prepareFailed = true;
            }
        }
    }

    // ------------------------------------------------------------------ Arena-Wahl (Verlierer der letzten Runde)

    private Side lastLoser;
    private Side voteSide;
    private List<ArenaInfo> voteOptions;
    private int voteTicks;

    /** Wählt gerade jemand die Arena? */
    public boolean voteOpen() { return voteOptions != null; }
    public List<ArenaInfo> voteOptions() { return voteOptions == null ? List.of() : voteOptions; }
    public int voteSecondsLeft() { return Math.max(0, (voteTicks + 19) / 20); }
    public boolean canVote(ArenaPlayer ap) { return voteOptions != null && ap != null && ap.side() == voteSide; }

    private boolean startVote() {
        if (!cfg.arenaVote || round <= 1 || sandbox || lastLoser == null || lastLoser.eliminated()) return false;
        boolean online = false;
        for (ArenaPlayer ap : lastLoser.members()) if (ap.isOnline()) online = true;
        if (!online || arenas.arenas().size() < 2) return false;
        ArenaInfo a = arenas.nextInRotation(), b = arenas.nextInRotation();
        if (b.id().equals(a.id())) b = arenas.nextInRotation();
        if (b.id().equals(a.id())) return false;
        voteOptions = List.of(a, b);
        voteSide = lastLoser;
        voteTicks = cfg.arenaVoteSeconds * 20;
        List<String> names = new ArrayList<>();
        for (ArenaPlayer ap : voteSide.members()) names.add(ap.name());
        plugin.getLogger().info("Arena-Wahl: " + String.join(" & ", names) + " wählt zwischen " + a.displayName() + " und " + b.displayName());
        broadcast("<gold>" + String.join(" & ", names) + (names.size() > 1 ? " <gray>wählen" : " <gray>wählt") + " die nächste Arena: <white>" + a.displayName() + " <gray>oder <white>" + b.displayName());
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (voteOptions == null) return;
            for (ArenaPlayer ap : voteSide.members()) {
                Player p = ap.player();
                if (p == null) continue;
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 1.2f);
                if (ap.draft() == null) new de.marc.arena.game.ui.ArenaVoteMenu(p, this).open();
                else p.sendMessage(Text.msg("<gold>Du darfst die nächste Arena wählen: <yellow>/arenawahl"));
            }
        }, 30L);
        return true;
    }

    private void tickVote() {
        if (voteOptions == null) return;
        if (--voteTicks <= 0 || (cfg.waitForReady && everyoneReady())) resolveVote(null, null);
        else if (voteTicks % 20 == 0) {
            for (ArenaPlayer ap : players.values()) {
                Player p = ap.player();
                if (p == null || ap.draft() != null) continue;
                if (ap.side() == voteSide) p.sendActionBar(Text.mm("<gold>Wähle die nächste Arena <gray>(" + voteSecondsLeft() + " s) <dark_gray>· <yellow>/arenawahl"));
            }
        }
    }

    /** Wahl treffen; index -1 oder null = Zufall aus den beiden Vorschlägen. */
    public void resolveVote(ArenaPlayer chooser, Integer index) {
        if (voteOptions == null) return;
        if (chooser != null && chooser.side() != voteSide) return;
        boolean random = index == null || index < 0 || index >= voteOptions.size();
        ArenaInfo pick = random ? voteOptions.get(this.random.nextInt(voteOptions.size())) : voteOptions.get(index);
        voteOptions = null;
        voteSide = null;
        plugin.getLogger().info("Arena-Wahl: " + pick.displayName() + (random ? " (Zufall)" : " (gewählt von " + chooser.name() + ")"));
        broadcast("<gray>Nächste Arena: <gold><bold>" + pick.displayName() + "</bold> <dark_gray>("
                + (random ? "Zufall" : "gewählt von " + chooser.name()) + ")");
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null) continue;
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof de.marc.arena.game.ui.ArenaVoteMenu) p.closeInventory();
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.1f);
            p.sendActionBar(Text.mm("<gray>Nächste Arena: <gold>" + pick.displayName()));
        }
        prepareWith(generation, pick);
    }

    private boolean arenasReady() {
        if (pendingPrepares > 0) return false;
        for (Bout b : bouts) if (b.instance() == null) return false;
        return true;
    }

    /** Vorbereitung ohne Zeitlimit: wartet noch auf "Bereit" (bis alle bereit sind, steht die Zeit still). */
    public boolean waitingForReady() {
        return phase == Phase.PREPARATION && cfg.waitForReady && phaseTicks > cfg.readySkipSeconds * 20;
    }

    /** {bereit, gesamt} der aktiven Spieler, die online sind. */
    public int[] readyCount() {
        int r = 0, n = 0;
        for (ArenaPlayer ap : activePlayers()) {
            if (!ap.isOnline()) continue;
            n++;
            if (ap.ready()) r++;
        }
        return new int[]{r, n};
    }

    /** Durch das Sternentor laufen = bereit (zusätzlich zum Hotbar-Knopf). */
    private void checkGateReady() {
        List<Location> v = arenas.lobbyMarkers("sky_vortex");
        if (v.isEmpty()) return;
        Location g = v.get(0);
        for (ArenaPlayer ap : activePlayers()) {
            Player p = ap.player();
            if (p == null || ap.ready() || draft.pending(ap) || !p.getWorld().equals(g.getWorld())) continue;
            Location l = p.getLocation();
            double dx = l.getX() - g.getX(), dy = l.getY() - g.getY(), dz = l.getZ() - g.getZ();
            if (Math.abs(dx) < 5.0 && dy > -6 && dy < 5 && dz > -0.5 && dz < 1.6) {
                toggleReady(ap, p);
                p.showTitle(net.kyori.adventure.title.Title.title(Text.mm(""), Text.mm("<green><bold>Bereit!</bold> <gray>– durchs Tor"),
                        net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(100), java.time.Duration.ofMillis(1200), java.time.Duration.ofMillis(300))));
            }
        }
    }

    /** Seit wann (Server-Tick) alle außer einem bereit sind; -1 = nicht der Fall. */
    private int allButOneSince = -1, lastScare = -1;

    /** Wartet die Runde nur noch auf einen Spieler, bekommt er nach 30 s (dann alle 20 s) einen Jumpscare – nur er. */
    private void checkLastNotReady() {
        int now = org.bukkit.Bukkit.getCurrentTick();
        int[] rc = readyCount();
        ArenaPlayer late = null;
        if (waitingForReady() && rc[1] >= 2 && rc[0] == rc[1] - 1)
            for (ArenaPlayer ap : activePlayers()) if (ap.isOnline() && !ap.ready()) { late = ap; break; }
        if (late == null) { allButOneSince = -1; lastScare = -1; return; }
        if (allButOneSince < 0) allButOneSince = now;
        boolean first = lastScare < 0 && now - allButOneSince >= 30 * 20;
        boolean again = lastScare >= 0 && now - lastScare >= 20 * 20;
        if (!first && !again) return;
        lastScare = now;
        Player p = late.player();
        if (p == null) return;
        closeMenu(p);
        if (de.marc.arena.game.ui.Screen.pack(p)) {
            de.marc.arena.game.ui.Screen.title(p, de.marc.arena.game.ui.Screen.overlay("fx_jumpscare", null), net.kyori.adventure.text.Component.empty(), 0, 26, 6);
            de.marc.arena.game.ui.Screen.sound(p, "lobby.jumpscare", 1f, 1f);
        } else {
            showTitle(p, "<dark_red><bold>BUH!", "<red>Alle warten auf dich!", 0, 30, 8);
        }
        p.playSound(p.getLocation(), Sound.ENTITY_GHAST_SCREAM, 1f, 0.6f);
        p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_SCREAM, 1f, 0.7f);
        p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.DARKNESS, 40, 0, false, false, false));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) p.sendActionBar(Text.mm("<red><bold>Alle anderen sind bereit!</bold> <gray>Klick auf <green>Bereit</green> oder lauf durchs Sternentor."));
        }, 34L);
    }

    private void tickPreparation() {
        tickVote();
        if (org.bukkit.Bukkit.getCurrentTick() % 5 == 0) { checkGateReady(); checkLastNotReady(); }
        if (waitingForReady()) {
            if (everyoneReady()) {
                phaseTicks = cfg.readySkipSeconds * 20;
                broadcast("<green>Alle sind bereit!");
            }
            return;
        }
        phaseTicks--;
        if (phaseTicks > cfg.readySkipSeconds * 20 && everyoneReady()) {
            phaseTicks = cfg.readySkipSeconds * 20;
            broadcast("<green>Alle sind bereit!");
        }
        if (phaseTicks > 0 && phaseTicks % 20 == 0 && phaseTicks <= 100) {
            soundAll(Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, 1.5f);
        }
        if (phaseTicks <= 0) endPreparation();
    }

    private boolean everyoneReady() {
        boolean any = false;
        for (ArenaPlayer ap : activePlayers()) {
            if (!ap.isOnline()) continue;
            any = true;
            if (!ap.ready()) return false;
        }
        return any && draft.allChosen();
    }

    public void toggleReady(ArenaPlayer ap, Player p) {
        if (phase != Phase.PREPARATION || ap.side().eliminated()) return;
        if (!ap.ready() && draft.pending(ap)) {
            p.sendActionBar(Text.mm("<red>Wähle zuerst deine Mutation!"));
            return;
        }
        ap.setReady(!ap.ready());
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, ap.ready() ? 1.6f : 0.8f);
        broadcast(ap.side().color().tag() + ap.name() + (ap.ready() ? " <green>ist bereit." : " <yellow>ist nicht mehr bereit."));
        LobbyItems.give(p, ap, this);
    }

    private void endPreparation() {
        if (voteOptions != null) resolveVote(null, null);
        draft.autoChooseAll();
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p != null) closeMenu(p);
        }
        if (prepareFailed) {
            stop("Die Arena konnte nicht aufgebaut werden – Match abgebrochen.");
            return;
        }
        if (arenasReady()) {
            startIntro();
        } else {
            phase = Phase.WAITING;
            waitingTicks = 0;
            phaseTotal = phaseTicks = 0;
            broadcast("<yellow>Die Arena wird noch aufgebaut …");
        }
    }

    private void tickWaiting() {
        waitingTicks++;
        if (prepareFailed) { stop("Die Arena konnte nicht aufgebaut werden – Match abgebrochen."); return; }
        if (arenasReady()) startIntro();
        else if (waitingTicks > 20 * 120) stop("Arena-Aufbau dauert zu lange – Match abgebrochen.");
    }

    // ------------------------------------------------------------------ Ankündigung

    /** Läuft gerade das Intro einer Special-Arena? (Teil der Ankündigungs-Phase; Countdown beginnt erst danach) */
    private boolean intro;
    private int introsLeft;
    public boolean introRunning() { return intro; }

    private void startIntro() {
        if (arena == null || !arena.special()) { startAnnounce(false); return; }
        phase = Phase.ANNOUNCE;
        intro = true;
        introsLeft = 0;
        int len = 0, gen = generation;
        for (ArenaPlayer ap : players.values()) {
            ap.setAliveInRound(false);
            Player p = ap.player();
            if (p != null) hideHud(p);
        }
        for (Bout b : bouts) {
            List<Player> watch = new ArrayList<>();
            for (ArenaPlayer ap : players.values()) {
                if (ap.player() == null) continue;
                Bout own = null;
                for (Bout o : bouts) if (o.sides().contains(ap.side())) own = o;
                if (own == b || own == null && b == bouts.get(0)) watch.add(ap.player());
            }
            if (watch.isEmpty()) continue;
            introsLeft++;
            try {
                len = Math.max(len, b.instance().playIntro(watch, () -> {
                    if (gen != generation || finished || !intro) return;
                    if (--introsLeft <= 0) introDone();
                }));
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Intro fehlgeschlagen", e);
                introsLeft--;
                b.instance().cancelIntro();
            }
        }
        phaseTotal = phaseTicks = Math.max(1, len);
        if (len == 0) introDone();
    }

    private void hideHud(Player p) {
        closeMenu(p);
        PlayerStates.spectator(p);
        bossbar.hide(p);
        board.detach(p);
        cinema.introBlack(p, 34);
    }

    private void introDone() {
        intro = false;
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null) continue;
            board.attach(p);
            bossbar.show(p);
        }
        startAnnounce(true);
    }

    private void startAnnounce(boolean afterIntro) {
        phase = Phase.ANNOUNCE;
        phaseTotal = phaseTicks = afterIntro ? 130 : cfg.announceSeconds * 20;
        Set<ArenaPlayer> placed = new HashSet<>();
        for (Bout bout : bouts) {
            ArenaInstance inst = bout.instance();
            int sideCount = bout.sides().size();
            int humans = 0;
            for (Side s : bout.sides()) for (ArenaPlayer ap : s.members()) if (ap.isOnline()) humans++;
            for (int i = 0; i < sideCount; i++) {
                Side side = bout.sides().get(i);
                if (side.isAi()) {
                    int count = training.botCount(round, humans);
                    List<Location> botSpawns;
                    try { botSpawns = inst.spawns(i, sideCount, count); } catch (Exception e) { botSpawns = List.of(); }
                    training.spawnRound(bout, side, botSpawns, count, round);
                    continue;
                }
                List<ArenaPlayer> online = new ArrayList<>();
                for (ArenaPlayer ap : side.members()) {
                    ap.setBout(bout);
                    ap.setAliveInRound(false);
                    if (ap.isOnline()) online.add(ap);
                }
                List<Location> spawns;
                try {
                    spawns = inst.spawns(i, sideCount, Math.max(1, online.size()));
                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING, "spawns() fehlgeschlagen", e);
                    spawns = List.of();
                }
                for (int j = 0; j < online.size(); j++) {
                    ArenaPlayer ap = online.get(j);
                    Player p = ap.player();
                    Location loc = spawns.isEmpty() ? inst.center().clone().add(0, 1, 0) : spawns.get(j % spawns.size());
                    makeFighter(ap, p, loc);
                    placed.add(ap);
                }
            }
        }
        // Ausgeschiedene schauen zu
        for (ArenaPlayer ap : players.values()) {
            if (placed.contains(ap)) continue;
            Player p = ap.player();
            if (p == null) continue;
            makeSpectator(ap, p, null);
            if (resting != null && ap.side() == resting) watchDuel(ap, p);
        }
        List<String> plan = new ArrayList<>();
        for (Bout b : bouts) plan.add(String.join(" gegen ", b.sides().stream().map(Side::plainName).toList()));
        plugin.getLogger().info("Runde " + round + ": " + String.join(" | ", plan) + (resting == null ? "" : " · setzt aus: " + resting.plainName())
                + " · Leben " + String.join(", ", sides.stream().map(s -> s.plainName() + " " + s.lives()).toList()));
        String name = arena == null ? "Arena" : arena.displayName();
        String desc = arena == null ? "" : arena.description();
        cinema.startRound(phaseTotal, afterIntro);
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null || de.marc.arena.game.ui.Screen.pack(p)) continue;
            showTitle(p, "<gradient:#ffd36b:#ff6b6b><bold>" + name + "</bold></gradient>", "<gray>" + desc, 5, phaseTotal, 5);
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.3f);
            p.sendActionBar(Text.mm("<yellow><bold>" + cfg.announceSeconds));
        }
        broadcast("<gold>» Arena: <white><bold>" + name + "</bold> <dark_gray>– <gray>" + desc);
        if (bouts.size() > 1) {
            List<String> duels = new ArrayList<>();
            for (Bout b : bouts) {
                List<String> n = new ArrayList<>();
                for (Side s : b.sides()) n.add(s.displayName());
                duels.add(String.join(" <dark_gray>vs ", n));
            }
            broadcast("<gray>Duelle: " + String.join(" <dark_gray>| ", duels));
        }
    }

    /** Aussetzende Runde: einem Kämpfer folgen und Bescheid geben. */
    private void watchDuel(ArenaPlayer ap, Player p) {
        Side next = bouts.get(0).sides().get(random.nextInt(bouts.get(0).sides().size()));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || p.getGameMode() != GameMode.SPECTATOR || finished) return;
            for (ArenaPlayer f : next.members()) if (f.player() != null && f.aliveInRound()) { p.setSpectatorTarget(f.player()); break; }
            ctx.actionBar(p, "<aqua>Du setzt diese Runde aus und schaust zu <dark_gray>· <gray>nächste Runde bist du wieder dran");
        }, 10L);
    }

    private void makeFighter(ArenaPlayer ap, Player p, Location loc) {
        closeMenu(p);
        ap.setAliveInRound(true);
        ap.clearCombatMemory();
        ap.clearHealBlock();
        PlayerStates.fighter(p);
        p.teleport(loc);
        StatApplier.apply(p, ap.stats());
        p.setHealth(StatApplier.maxHealth(p));
        loadouts.equip(ap, p);
        abilities.giveItems(ap, p);
        frozen.add(ap.uuid());
    }

    /** Jeder gegen Jeden: wer sein Duell hinter sich hat, schaut dem noch laufenden Duell zu. */
    private void spectateOtherBout(Bout done) {
        Bout other = null;
        for (Bout b : bouts) if (b != done && !b.ended() && b.instance() != null) { other = b; break; }
        if (other == null) return;
        Location view = other.instance().center().clone().add(0, 12, 0);
        Player follow = null;
        for (ArenaPlayer f : other.alive()) { Player fp = f.player(); if (fp != null && f.aliveInRound()) { follow = fp; break; } }
        Player target = follow;
        for (ArenaPlayer ap : done.participants()) {
            Player p = ap.player();
            if (p == null) continue;
            frozen.remove(ap.uuid());
            PlayerStates.spectator(p);
            p.teleport(view);
            de.marc.arena.game.util.Chat.send(p, Text.msg("<gray>Du schaust dem anderen Duell zu. <dark_gray>(Linksklick auf einen Spieler: ihm folgen)"));
            if (target != null) plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (p.isOnline() && p.getGameMode() == GameMode.SPECTATOR && target.isOnline()) p.setSpectatorTarget(target);
            }, 10L);
        }
    }

    /** Macht den Spieler zum Zuschauer (folgt einem lebenden Verbündeten, sonst über der Arena). */
    public void makeSpectator(ArenaPlayer ap, Player p, Location at) {
        frozen.remove(ap.uuid());
        PlayerStates.spectator(p);
        Bout b = ap.bout() != null ? ap.bout() : (bouts.isEmpty() ? null : bouts.get(0));
        Location target = at;
        if (target == null && b != null && b.instance() != null) target = b.instance().center().clone().add(0, 12, 0);
        if (target != null) {
            ArenaInstance inst = b == null ? null : b.instance();
            if (inst != null && target.getY() < inst.voidY() + 3) target = inst.center().clone().add(0, 12, 0);
            p.teleport(target);
        }
        if (ap.side() != null) {
            for (ArenaPlayer ally : ap.side().members()) {
                Player ap2 = ally.player();
                if (ally != ap && ap2 != null && isFighting(ap2)) {
                    plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                        if (p.isOnline() && p.getGameMode() == GameMode.SPECTATOR && ap2.isOnline()) p.setSpectatorTarget(ap2);
                    }, 5L);
                    break;
                }
            }
        }
    }

    private void tickAnnounce() {
        if (intro) { if (phaseTicks > 1) phaseTicks--; return; }
        phaseTicks--;
        try { cinema.announceTick(phaseTotal - phaseTicks); } catch (Exception e) { plugin.getLogger().log(Level.WARNING, "Runden-Start", e); }
        if (phaseTicks > 0 && phaseTicks % 20 == 0) {
            int secs = phaseTicks / 20;
            for (ArenaPlayer ap : players.values()) {
                Player p = ap.player();
                if (p == null || de.marc.arena.game.ui.Screen.pack(p)) continue;
                String color = secs == 1 ? "<red>" : secs == 2 ? "<gold>" : "<yellow>";
                if (secs <= 2) showTitle(p, color + "<bold>" + secs, "<gray>" + (arena == null ? "" : arena.displayName()), 0, 22, 0);
                p.sendActionBar(Text.mm(color + "<bold>" + secs));
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, secs == 1 ? 1.2f : 0.9f);
            }
        }
        if (phaseTicks <= 0) startCombat();
    }

    // ------------------------------------------------------------------ Kampf

    private void startCombat() {
        phase = Phase.COMBAT;
        combatTick = 0;
        frozen.clear();
        training.activateRound();
        for (Bout bout : bouts) {
            List<Player> fighters = new ArrayList<>();
            for (ArenaPlayer ap : bout.alive()) fighters.add(ap.player());
            try {
                bout.instance().startRound(fighters);
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "startRound fehlgeschlagen", e);
            }
            try { bout.setInitialRadius(bout.instance().ringRadius()); } catch (Exception ignored) {}
        }
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null) continue;
            if (ap.aliveInRound()) {
                abilities.reset(ap, p, null);
                hooks.roundStart(ap);
                StatApplier.apply(p, ap.stats());
                if (!de.marc.arena.game.ui.Screen.pack(p)) showTitle(p, "<red><bold>KAMPF!", "<gray>Viel Glück", 0, 20, 10);
            }
            if (de.marc.arena.game.ui.Screen.pack(p)) { cinema.fight(p); continue; }
            p.playSound(p.getLocation(), Sound.EVENT_RAID_HORN, 0.9f, 1.2f);
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.4f, 1.6f);
        }
        for (Bout bout : bouts) checkBout(bout);
    }

    private void tickCombat() {
        combatTick++;
        for (Bout bout : bouts) {
            if (bout.ended()) continue;
            ArenaInstance inst = bout.instance();
            for (ArenaPlayer ap : bout.alive()) {
                if (phase != Phase.COMBAT || bout.ended()) break;
                Player p = ap.player();
                if (p == null || !ap.aliveInRound()) continue;
                double voidY;
                try { voidY = inst.voidY(); } catch (Exception e) { voidY = inst.center().getY() - 25; }
                if (p.getLocation().getY() < voidY && manager.admin().god(p.getUniqueId())) {
                    Location safe;
                    try { safe = inst.randomPointInRing(); } catch (Exception e) { safe = null; }
                    p.teleport(safe != null ? safe.clone().add(0, 1, 0) : inst.center().clone().add(0, 2, 0));
                    p.setFallDistance(0);
                    continue;
                }
                if (p.getLocation().getY() < voidY || !p.getWorld().equals(inst.center().getWorld())) {
                    if (p.getWorld().equals(inst.center().getWorld()) && (inst.shielded(p) || inst.rescue(p))) continue;
                    tracker.eliminate(ap, null, null, "ist ins Nichts gestürzt");
                    continue;
                }
                if (combatTick % 5 == 0) hooks.tick(ap, combatTick);
                if (combatTick % 20 == 0 && ap.aliveInRound()) {
                    double regen = ap.stats().get(StatType.REGENERATION);
                    if (regen > 0) ctx.heal(p, regen);
                    StatApplier.apply(p, ap.stats());
                }
            }
            if (combatTick == cfg.launenAtSeconds * 20 && (arena == null || !arena.special()) && round >= cfg.launenFromRound && !sandbox && random.nextDouble() < cfg.launenChance) {
                List<String> launen = new ArrayList<>(List.of("goldregen", "blutmond", "meteor", "schwerelos"));
                String aid = inst.arena() == null ? "" : inst.arena().id();
                if (aid.contains("inseln") || aid.contains("lava")) launen.remove("schwerelos");
                inst.triggerEvent(launen.get(random.nextInt(launen.size())));
            }
            if (!bout.goldPileSpawned() && combatTick >= Math.max(1, cfg.goldPileDelaySeconds * 20 - 100) && !bout.ended()) {
                bout.setGoldPileSpawned();
                spawnGoldPile(bout);
            }
        }
        if (phase != Phase.COMBAT) return;
        training.tick(combatTick);
        if (phase != Phase.COMBAT) return;
        tickGoldPiles();
        if (combatTick % 20 == 0) retargetSummons();
        if (phase == Phase.COMBAT && combatTick >= cfg.combatLimitSeconds * 20) resolveByHealth();
    }

    private void tickSandbox() {
        training.tick(ticks);
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null || !isFighting(p)) continue;
            if (ticks % 5 == 0) hooks.tick(ap, (int) ticks);
            if (ticks % 20 == 0) {
                double regen = ap.stats().get(StatType.REGENERATION);
                if (regen > 0) ctx.heal(p, regen);
                StatApplier.apply(p, ap.stats());
            }
        }
        if (ticks % 20 == 0) retargetSummons();
    }

    private void spawnGoldPile(Bout bout) {
        try {
            Location loc = bout.instance().randomPointInRing();
            if (loc == null) return;
            // auf festen Boden absenken
            Location g = loc.clone();
            g.setY(Math.floor(g.getY()) + 1);
            for (int i = 0; i < 10 && g.clone().subtract(0, 1, 0).getBlock().isPassable(); i++) g.subtract(0, 1, 0);
            goldPiles.add(new GoldPile(bout, plugin, g.add(0, 0.0, 0), cfg.goldPile, cfg.goldPileMode, cfg.goldPileCaptureTicks));
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Goldhaufen konnte nicht erscheinen", e);
        }
    }

    private void tickGoldPiles() {
        for (GoldPile pile : new ArrayList<>(goldPiles)) {
            if (pile.done()) { goldPiles.remove(pile); continue; }
            Player winner;
            try { winner = pile.tick(pile.bout().alive().stream().filter(a -> a.player() != null && isFighting(a.player())).toList()); }
            catch (Exception e) { plugin.getLogger().log(Level.WARNING, "Goldhaufen-Fehler", e); pile.remove(); continue; }
            if (winner == null) continue;
            ArenaPlayer ap = player(winner);
            if (ap == null) continue;
            int got = ctx.giveGold(ap, cfg.goldPile, "Goldhaufen", true);
            for (ArenaPlayer o : pile.bout().participants()) {
                Player op = o.player();
                if (op != null) de.marc.arena.game.util.Chat.send(op, Text.msg(ap.side().color().tag() + ap.name() + " <gray>schnappt sich den Goldhaufen <gold>(+" + got + ")"));
            }
        }
    }

    private void clearGoldPiles() {
        for (GoldPile pile : goldPiles) pile.remove();
        goldPiles.clear();
    }

    private void retargetSummons() {
        for (Entity e : resources.summons()) {
            if (!(e instanceof Mob mob)) continue;
            UUID owner = resources.ownerOf(e);
            Player ownerP = owner == null ? null : Bukkit.getPlayer(owner);
            if (ownerP == null) continue;
            if (mob.getTarget() != null && ctx.isEnemyTarget(ownerP, mob.getTarget())) continue;
            mob.setTarget(ctx.nearestTargetFrom(ownerP, mob.getLocation(), 32));
        }
    }

    /** Wird nach jedem Ausscheiden aufgerufen. */
    public void checkBout(Bout bout) {
        if (bout == null || bout.ended() || phase != Phase.COMBAT) return;
        List<Side> alive = bout.aliveSides();
        if (alive.size() > 1) return;
        Side winner = alive.isEmpty() ? lastStanding.get(bout) : alive.get(0);
        endBout(bout, winner, null);
    }

    void noteEliminated(Bout bout, Side side) {
        if (bout != null) lastStanding.put(bout, side);
    }

    private void endBout(Bout bout, Side winner, String note) {
        bout.end(winner);
        stopInstance(bout);
        if (note != null) {
            for (ArenaPlayer ap : bout.participants()) {
                Player p = ap.player();
                if (p != null) de.marc.arena.game.util.Chat.send(p, Text.msg(note));
            }
        }
        boolean all = true;
        for (Bout b : bouts) if (!b.ended()) { all = false; break; }
        if (all) {
            endRound();
        } else {
            if (winner != null) {
                for (ArenaPlayer ap : winner.members()) {
                    Player p = ap.player();
                    if (p != null) showTitle(p, "<green><bold>Gewonnen!", "<gray>Du schaust jetzt dem anderen Duell zu …", 5, 40, 10);
                }
            }
            spectateOtherBout(bout);
        }
    }

    private void resolveByHealth() {
        for (Bout bout : bouts) {
            if (bout.ended()) continue;
            Side best = null;
            double bestScore = -1;
            for (Side s : bout.aliveSides()) {
                double score = s.isAi() ? training.healthScore(bout, s) : 0;
                for (ArenaPlayer ap : s.members()) {
                    Player p = ap.player();
                    if (p != null && ap.aliveInRound()) score += p.getHealth() / StatApplier.maxHealth(p);
                }
                if (score > bestScore || (Math.abs(score - bestScore) < 1e-6 && random.nextBoolean())) {
                    best = s;
                    bestScore = score;
                }
            }
            endBout(bout, best, "<yellow>Zeit abgelaufen! " + (best == null ? "" : best.displayName() + " <yellow>hat mehr Leben übrig."));
            if (finished || phase != Phase.COMBAT) return;
        }
    }

    // ------------------------------------------------------------------ Rundenende

    private void endRound() {
        phase = Phase.ROUND_END;
        phaseTotal = phaseTicks = cfg.roundEndSeconds * 20;
        frozen.clear();
        cinema.beforeRoundEnd();
        int loss = lossIn(round);
        Map<ArenaPlayer, List<String>> income = new LinkedHashMap<>();
        List<String> summary = new ArrayList<>();

        for (Bout bout : bouts) {
            for (ArenaPlayer ap : bout.participants()) {
                Player p = ap.player();
                if (p != null && ap.aliveInRound()) loadouts.harvest(ap, p);
            }
        }
        lastLoser = null;
        for (Bout bout : bouts) {
            Side winner = bout.winner();
            List<String> losers = new ArrayList<>();
            for (Side side : bout.sides()) {
                boolean won = side == winner;
                if (won) {
                    side.setLossStreak(0);
                    side.addRoundWon();
                    for (ArenaPlayer ap : side.members()) {
                        int g = ctx.giveGold(ap, cfg.winGold, null, true);
                        income.computeIfAbsent(ap, k -> new ArrayList<>()).add("<green>+" + g + " Sieg");
                    }
                } else {
                    int livesBefore = side.lives();
                    side.setLives(livesBefore - loss);
                    if (side.eliminated()) side.markOut(round, livesBefore);
                    side.setLossStreak(side.lossStreak() + 1);
                    if (!side.eliminated() && side.lives() > 0 && (lastLoser == null || side.lives() < lastLoser.lives())) lastLoser = side;
                    losers.add(side.displayName());
                    int bonus = Math.min(cfg.lossStreakMax, side.lossStreak() * cfg.lossStreakGold);
                    for (ArenaPlayer ap : side.members()) {
                        int g = ctx.giveGold(ap, bonus, null, true);
                        if (g > 0) income.computeIfAbsent(ap, k -> new ArrayList<>()).add("<aqua>+" + g + " Aufholbonus");
                    }
                }
                for (ArenaPlayer ap : side.members()) hooks.roundEnd(ap, won);
            }
            summary.add((winner == null ? "<gray>Niemand" : winner.displayName()) + " <gray>besiegt " + String.join("<gray>, ", losers)
                    + " <red>(−" + loss + " ❤)");
        }
        if (resting != null) for (ArenaPlayer ap : resting.members()) {   // Aussetzen kostet nichts: halber Siegbonus
            int g = ctx.giveGold(ap, cfg.winGold / 2, null, true);
            income.computeIfAbsent(ap, k -> new ArrayList<>()).add("<aqua>+" + g + " Pause");
        }
        for (ArenaPlayer ap : players.values()) {
            if (ap.bout() == null && ap.side() != resting) continue;
            int g = ctx.giveGold(ap, cfg.baseIncome + cfg.baseIncomePerRound * Math.max(0, round - 1), null, true);
            income.computeIfAbsent(ap, k -> new ArrayList<>()).add(0, "<yellow>+" + g + " Einkommen");
        }
        training.clearRound();
        resources.cleanup();
        clearGoldPiles();

        broadcast("<gold><bold>Runde " + round + " vorbei");
        for (String s : summary) broadcast(s);
        cinema.roundEnd(phaseTotal, loss, income);
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null || ap.bout() == null || de.marc.arena.game.ui.Screen.pack(p)) continue;
            boolean won = ap.bout().winner() == ap.side();
            if (won) {
                showTitle(p, "<green><bold>SIEG!", "<gold>+" + cfg.winGold + " Gold", 5, 60, 15);
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            } else {
                showTitle(p, "<red><bold>NIEDERLAGE", "<red>−" + loss + " ❤ <gray>(noch " + ap.side().lives() + ")", 5, 60, 15);
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_HURT, 0.6f, 0.8f);
            }
            List<String> lines = income.get(ap);
            if (lines != null) de.marc.arena.game.util.Chat.send(p, Text.msg("<gold>Gold: " + String.join(" <dark_gray>· ", lines) + " <dark_gray>→ <yellow>" + ap.gold()));
        }
        for (Side s : sides) {
            if (s.eliminated() && s.lives() == 0 && s.lossStreak() > 0 && wasInRound(s)) {
                broadcast("<dark_red>☠ " + s.displayName() + " <red>ist ausgeschieden!");
                soundAll(Sound.ENTITY_WITHER_DEATH, 0.5f, 1.2f);
            }
        }
    }

    private boolean wasInRound(Side s) {
        for (Bout b : bouts) if (b.sides().contains(s)) return true;
        return false;
    }

    private void afterRoundEnd() {
        List<Side> alive = new ArrayList<>();
        for (Side s : sides) if (!s.eliminated()) alive.add(s);
        if (trainingMatch && alive.stream().allMatch(Side::isAi) && !alive.isEmpty()) {
            // Training: alle Menschen raus – die KI-Seite mit den meisten Leben gewinnt
            Side best = alive.get(0);
            for (Side s : alive) if (s.lives() > best.lives()) best = s;
            endMatch(best);
            return;
        }
        if (alive.size() <= 1) {
            endMatch(alive.isEmpty() ? null : alive.get(0));
        } else {
            round++;
            beginPreparation();
        }
    }

    // ------------------------------------------------------------------ Matchende

    private void endMatch(Side winner) {
        phase = Phase.ENDED;
        matchWinner = winner;
        phaseTotal = phaseTicks = cfg.matchEndSeconds * 20;
        for (ArenaPlayer ap : players.values()) {
            Player p = ap.player();
            if (p == null) continue;
            closeMenu(p);
            PlayerStates.lobby(p, arenas, true);
            LobbyItems.giveIdle(p);
            if (de.marc.arena.game.ui.Screen.pack(p)) continue;
            if (winner != null && ap.side() == winner) {
                showTitle(p, "<gradient:#ffd700:#ff8c00><bold>SIEG!</bold></gradient>", "<yellow>Ihr habt die Arena erobert!", 10, 100, 20);
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            } else {
                showTitle(p, "<red><bold>Niederlage", winner == null ? "<gray>Unentschieden" : winner.displayName() + " <gray>gewinnt", 10, 100, 20);
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.4f, 1.4f);
            }
        }
        broadcast("<gradient:#ffd700:#ff8c00><bold>══════ MATCHENDE ══════</bold></gradient>");
        broadcast(winner == null ? "<gray>Kein Sieger." : "<gold>Sieger: " + winner.displayName() + " <gray>mit <red>" + winner.lives() + " ❤ <gray>Rest-Leben");
        for (Side s : sides) {
            for (ArenaPlayer ap : s.members()) {
                List<String> muts = new ArrayList<>();
                for (Mutation m : ap.mutations()) muts.add(Text.color(m.rarity()) + m.name());
                broadcastNoPack(s.color().tag() + ap.name() + " <dark_gray>» <white>" + ap.kills() + "<gray> Kills, <white>" + ap.deaths()
                        + "<gray> Tode, <white>" + ap.assists() + "<gray> Assists, <white>" + Math.round(ap.damageDealt())
                        + "<gray> Schaden, <gold>" + ap.goldEarned() + "<gray> Gold");
                if (!muts.isEmpty()) broadcastNoPack("   <dark_gray>Mutationen: " + String.join("<dark_gray>, ", muts));
            }
        }
        if (trainingMatch) broadcast("<gray>Solo-Training – zählt nicht für die Hall of Fame.");
        else for (ArenaPlayer ap : players.values()) {
            manager.hallOfFame().record(ap.uuid(), ap.name(), winner != null && ap.side() == winner, ap.kills(), ap.deaths(),
                    ap.assists(), ap.damageDealt(), ap.goldEarned(), ap.side().roundsWon());
        }
        manager.hallOfFame().save();
        // Pokale für die Sieger (Trophäenraum) und Tafel neu zeichnen
        if (!trainingMatch && winner != null && de.marc.arena.game.stats.TrophyService.get() != null) {
            boolean flawless = winner.roundsWon() >= round;
            for (ArenaPlayer ap : winner.members()) {
                boolean secret = false;
                for (Mutation m : ap.mutations()) if (m.rarity() == Rarity.SECRET) secret = true;
                var kind = secret ? de.marc.arena.game.stats.TrophyService.Kind.DIAMOND
                        : flawless ? de.marc.arena.game.stats.TrophyService.Kind.AMETHYST : de.marc.arena.game.stats.TrophyService.Kind.GOLD;
                try { de.marc.arena.game.stats.TrophyService.get().add(ap.uuid(), ap.name(), mode.displayName(), kind); }
                catch (Exception ex) { manager.plugin().getLogger().warning("Pokal: " + ex); }
            }
        }
        if (de.marc.arena.game.MutationsArenaPlugin.board() != null) de.marc.arena.game.MutationsArenaPlugin.board().render();
        cinema.matchEnd(winner, phaseTotal);
    }

    private void celebrate(Side winner) {
        Location base;
        try { base = arenas.lobbySpawn(); } catch (Exception e) { return; }
        Color c = winner == null ? Color.WHITE : Color.fromRGB(winner.color().text.value());
        for (int i = 0; i < 8; i++) {
            final int n = i;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                Location l = base.clone().add(random.nextGaussian() * 6, 4 + random.nextInt(4), random.nextGaussian() * 6);
                try {
                    Firework fw = l.getWorld().spawn(l, Firework.class, f -> {
                        FireworkMeta meta = f.getFireworkMeta();
                        meta.addEffect(FireworkEffect.builder().with(n % 2 == 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR)
                                .withColor(c, Color.YELLOW).withFade(Color.WHITE).trail(true).flicker(true).build());
                        meta.setPower(1);
                        f.setFireworkMeta(meta);
                    });
                    fw.setTicksToDetonate(10 + random.nextInt(15));
                } catch (Exception ignored) {}
            }, i * 12L);
        }
    }

    // ------------------------------------------------------------------ Mutationen

    /** Gibt einem Spieler eine Mutation (Draft oder /arena give). */
    public Mutation acquireMutation(ArenaPlayer ap, String id) {
        Player p = ap.player();
        if (p == null) {
            ap.pendingMutations().add(id);
            return null;
        }
        Mutation m = hooks.give(ap, p, id);
        if (m == null) return null;
        ctx.refreshStats(p);
        if (m.rarity() == Rarity.LEGENDARY || m.rarity() == Rarity.MYTHIC) {
            manager.hallOfFame().countDraw(ap.uuid(), ap.name(), m.rarity() == Rarity.MYTHIC);
        }
        if (m.rarity().special()) manager.hallOfFame().countSpecial(ap.uuid(), ap.name(), m.rarity());
        if (isFighting(p)) {
            if (m.kind() == MutationKind.ACTIVE) abilities.giveItems(ap, p);
            if (sandbox) {
                try { m.onRoundStart(); } catch (Throwable t) { plugin.getLogger().log(Level.WARNING, "onRoundStart von " + id, t); }
            }
        }
        return m;
    }

    public void onDraftChoice(ArenaPlayer ap) {
        Player p = ap.player();
        if (p != null && phase == Phase.PREPARATION) LobbyItems.give(p, ap, this);
    }

    public void openDraft(ArenaPlayer ap, Player p) {
        if (phase != Phase.PREPARATION) {
            p.sendMessage(Text.msg("<gray>Der Draft ist nur in der Vorbereitung offen."));
            return;
        }
        draft.open(ap, p);
    }

    public boolean isDraftMenu(Player p) {
        return p.getOpenInventory().getTopInventory().getHolder() instanceof de.marc.arena.game.draft.DraftView;
    }

    // ------------------------------------------------------------------ Verbindung

    public void onQuit(Player p) {
        ArenaPlayer ap = player(p);
        if (ap == null) return;
        frozen.remove(ap.uuid());
        if (phase == Phase.COMBAT && ap.aliveInRound()) {
            loadouts.harvest(ap, p);
            tracker.eliminate(ap, null, null, "hat das Spiel verlassen");
        } else if (phase == Phase.ANNOUNCE && ap.aliveInRound()) {
            loadouts.harvest(ap, p);
            ap.setAliveInRound(false);
        }
        bossbar.hide(p);
        board.detach(p);
        StatApplier.clear(p);
        OldPvp.disable(p);
        if (!sandbox && p.getWorld().equals(safeWorld())) {
            // Beim nächsten Einloggen sauber in der Lobby starten
            p.getInventory().clear();
            p.setGameMode(GameMode.ADVENTURE);
            try { p.teleport(arenas.lobbySpawn()); } catch (Exception ignored) {}
        }
    }

    public void onJoin(Player p) {
        ArenaPlayer ap = player(p);
        if (ap == null) return;
        ap.setName(p.getName());
        hooks.rebind(ap, p);
        for (String id : new ArrayList<>(ap.pendingMutations())) {
            ap.pendingMutations().remove(id);
            if (!ap.hasMutation(id)) hooks.give(ap, p, id);
        }
        OldPvp.enable(p, cfg.attackSpeed, cfg.noDamageTicks);
        StatApplier.apply(p, ap.stats());
        board.attach(p);
        bossbar.show(p);
        if (sandbox) return;
        switch (phase) {
            case PREPARATION, WAITING -> {
                toLobby(ap, p);
                if (draft.pending(ap)) plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (p.isOnline() && draft.pending(ap) && phase == Phase.PREPARATION) draft.open(ap, p);
                }, 20L);
            }
            case ANNOUNCE, COMBAT, ROUND_END -> {
                if (intro && !bouts.isEmpty()) { hideHud(p); bouts.get(0).instance().joinIntro(p); return; }
                makeSpectator(ap, p, null);
                p.sendMessage(Text.msg("<gray>Willkommen zurück! Du steigst in der nächsten Runde wieder ein."));
            }
            default -> {
                PlayerStates.lobby(p, arenas, true);
                LobbyItems.giveIdle(p);
            }
        }
    }

    public Side matchWinner() { return matchWinner; }

    /** /arena skip */
    public String skip() {
        switch (phase) {
            case PREPARATION -> { phaseTicks = 1; return "Vorbereitung übersprungen."; }
            case WAITING -> { return "Warte noch auf den Arena-Aufbau."; }
            case ANNOUNCE -> {
                if (intro) { for (Bout b : bouts) if (b.instance() != null) b.instance().skipIntro(); return "Intro übersprungen."; }
                phaseTicks = 1; return "Countdown übersprungen."; }
            case COMBAT -> { resolveByHealth(); return "Kampf beendet (Wertung nach Rest-Leben)."; }
            case ROUND_END -> { phaseTicks = 1; return "Rundenende übersprungen."; }
            case ENDED -> { phaseTicks = 1; return "Matchende übersprungen."; }
            default -> { return "Im Testmodus gibt es nichts zu überspringen."; }
        }
    }
}
