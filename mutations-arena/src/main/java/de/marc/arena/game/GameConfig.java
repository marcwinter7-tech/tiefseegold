package de.marc.arena.game;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Alle einstellbaren Zahlen aus config.yml (mit Standardwerten laut DESIGN.md). */
public final class GameConfig {

    public final int prepSeconds, prepDraftSeconds, announceSeconds, roundEndSeconds, combatLimitSeconds,
            goldPileDelaySeconds, matchEndSeconds, readySkipSeconds;
    /** true = keine Zeitbegrenzung in der Vorbereitung: die Runde startet, sobald alle „Bereit“ geklickt haben. */
    public final boolean waitForReady;
    public final int startLives, lossBase, livesTeam, livesFfa, lossStepTeam, lossStepFfa;
    public final int startGold, baseIncome, baseIncomePerRound, winGold, killGold, assistGold, lossStreakGold, lossStreakMax, goldPile;
    public final List<Integer> draftRounds;
    public final int freeRerolls;
    public final int[][] draftTable;
    public final double attackSpeed, damageTaken, bonusHealth;
    public final int noDamageTicks, assistSeconds, killCreditSeconds;
    public final int rerollTokenPrice;
    public final double sellFactor;
    public final int maxTalismans;
    public final Map<String, int[]> priceOverrides;
    public final int trainingBotsEarly, trainingBotsLate, trainingSecondBotRound;
    public final double trainingBowShare, trainingHealthBase, trainingHealthPerRound, trainingHealthMax;
    public final boolean localJoinLobby, arenaVote;
    public final int arenaVoteSeconds;
    /** Wahrscheinlichkeit pro Runde für eine Special-Arena (mit Intro). */
    public final double specialChance;
    public final boolean specialMatchball;
    /** Feuerring: Schrumpfen beginnt/endet nach so vielen Sekunden Kampf (nur Anzeige, die Arena steuert den Ring). */
    public final int ringStartSeconds, ringEndSeconds;
    /** Arena-Launen: ab welcher Runde, Wahrscheinlichkeit pro Runde, Zeitpunkt (s nach Kampfbeginn). */
    public final int launenFromRound, launenAtSeconds;
    public final double launenChance;
    /** Goldhaufen: "sofort" (drüberlaufen) oder "einnehmen" (2 s im Ring stehen). */
    public final String goldPileMode;
    public final int goldPileCaptureTicks;
    /** Chat-Nachrichten des Spiels während eines Matches (Standard: aus). */
    public final boolean matchChat;
    /** Sonderziehungen im Draft: Chance pro Karte und ab welchem Draft. */
    public final double cursedChance, secretChance, divineChance, glitchChance, evolutionChance;
    public final int cursedFromDraft, secretFromDraft, divineFromDraft, evolutionUntilDraft;

    private static final int[][] DEFAULT_TABLE = {
            {55, 35, 10, 0, 0, 0},
            {30, 40, 25, 5, 0, 0},
            {10, 30, 35, 20, 5, 0},
            {0, 15, 35, 32, 15, 3},
            {0, 5, 25, 35, 27, 8},
            {0, 0, 10, 35, 40, 15},
    };

    public GameConfig(FileConfiguration c) {
        prepSeconds = c.getInt("zeiten.vorbereitung", 25);
        prepDraftSeconds = c.getInt("zeiten.vorbereitung-draft", 45);
        announceSeconds = Math.max(1, c.getInt("zeiten.ankuendigung", 3));
        roundEndSeconds = c.getInt("zeiten.rundenende", 4);
        combatLimitSeconds = c.getInt("zeiten.kampf-limit", 150);
        goldPileDelaySeconds = c.getInt("zeiten.goldhaufen", 30);
        matchEndSeconds = c.getInt("zeiten.matchende", 12);
        readySkipSeconds = c.getInt("zeiten.alle-bereit", 3);
        waitForReady = c.getBoolean("zeiten.auf-bereit-warten", true);

        startLives = c.getInt("leben.start", 20);
        lossBase = c.getInt("leben.verlust-basis", 2);
        livesTeam = Math.max(1, c.getInt("leben.start-team", 36));
        livesFfa = Math.max(1, c.getInt("leben.start-ffa", 22));
        lossStepTeam = Math.max(1, c.getInt("leben.anstieg-team", 4));
        lossStepFfa = Math.max(1, c.getInt("leben.anstieg-ffa", 3));

        startGold = c.getInt("gold.start", 650);
        baseIncome = c.getInt("gold.grundeinkommen", 400);
        baseIncomePerRound = c.getInt("gold.grundeinkommen-pro-runde", 35);
        winGold = c.getInt("gold.sieg", 250);
        killGold = c.getInt("gold.kill", 100);
        assistGold = c.getInt("gold.assist", 50);
        lossStreakGold = c.getInt("gold.verlierer-bonus", 100);
        lossStreakMax = c.getInt("gold.verlierer-bonus-max", 400);
        goldPile = c.getInt("gold.goldhaufen", 100);
        launenFromRound = c.getInt("ereignisse.launen-ab-runde", 4);
        launenChance = c.getDouble("ereignisse.launen-chance", 0.3);
        launenAtSeconds = c.getInt("ereignisse.launen-nach", 18);
        goldPileMode = c.getString("goldhaufen.modus", "einnehmen");
        matchChat = c.getBoolean("chat.match-nachrichten", false);
        cursedChance = c.getDouble("draft.verflucht-chance", 0.025);
        cursedFromDraft = c.getInt("draft.verflucht-ab-draft", 2);
        secretChance = c.getDouble("draft.secret-chance", 0.004);
        secretFromDraft = c.getInt("draft.secret-ab-draft", 3);
        divineChance = c.getDouble("draft.goettlich-chance", 0.01);
        divineFromDraft = c.getInt("draft.goettlich-ab-draft", 2);
        glitchChance = c.getDouble("draft.glitch-chance", 0.03);
        evolutionChance = c.getDouble("draft.evolution-chance", 0.05);
        evolutionUntilDraft = c.getInt("draft.evolution-bis-draft", 3);
        goldPileCaptureTicks = Math.max(10, (int) Math.round(c.getDouble("goldhaufen.einnehmen-sekunden", 2.0) * 20));

        List<Integer> rounds = c.getIntegerList("draft.runden");
        draftRounds = rounds.isEmpty() ? List.of(1, 3, 5, 8, 11, 14) : List.copyOf(rounds);
        freeRerolls = c.getInt("draft.freie-rerolls", 1);
        int[][] table = new int[6][];
        List<?> raw = c.getList("draft.wahrscheinlichkeiten");
        for (int i = 0; i < 6; i++) {
            int[] row = DEFAULT_TABLE[i];
            if (raw != null && i < raw.size() && raw.get(i) instanceof List<?> l && l.size() == 6) {
                int[] parsed = new int[6];
                boolean ok = true;
                for (int j = 0; j < 6; j++) {
                    if (l.get(j) instanceof Number n) parsed[j] = Math.max(0, n.intValue()); else ok = false;
                }
                if (ok) row = parsed;
            }
            table[i] = row;
        }
        draftTable = table;

        attackSpeed = c.getDouble("kampf.angriffs-tempo", 4);
        damageTaken = Math.max(0.05, c.getDouble("kampf.schaden-faktor", 0.65));
        bonusHealth = Math.max(0, c.getDouble("kampf.herzen", 15) * 2 - 20);
        noDamageTicks = c.getInt("kampf.no-damage-ticks", 20);
        assistSeconds = c.getInt("kampf.assist-sekunden", 8);
        killCreditSeconds = c.getInt("kampf.kill-zuschreibung-sekunden", 10);

        rerollTokenPrice = c.getInt("shop.reroll-token", 400);
        sellFactor = c.getDouble("shop.verkauf-anteil", 0.5);
        maxTalismans = c.getInt("shop.max-talismane", 3);
        Map<String, int[]> overrides = new HashMap<>();
        ConfigurationSection prices = c.getConfigurationSection("shop.preise");
        if (prices != null) {
            for (String key : prices.getKeys(false)) {
                List<Integer> list = prices.getIntegerList(key);
                if (list.isEmpty() && prices.isInt(key)) list = List.of(prices.getInt(key));
                if (!list.isEmpty()) overrides.put(key, list.stream().mapToInt(Integer::intValue).toArray());
            }
        }
        priceOverrides = overrides;

        trainingBotsEarly = c.getInt("training.gegner-anfangs", 1);
        trainingBotsLate = c.getInt("training.gegner-spaeter", 2);
        trainingSecondBotRound = c.getInt("training.mehr-gegner-ab-runde", 4);
        trainingBowShare = c.getDouble("training.bogen-anteil", 0.3);
        trainingHealthBase = c.getDouble("training.leben-basis", 20);
        trainingHealthPerRound = c.getDouble("training.leben-pro-runde", 3);
        trainingHealthMax = c.getDouble("training.leben-max", 80);
        localJoinLobby = c.getBoolean("lokaltest.lobby-beim-join", false);
        arenaVote = c.getBoolean("zeiten.arena-wahl", true);
        specialChance = Math.max(0, Math.min(1, c.getDouble("special-arenen.chance", 0.08)));
        specialMatchball = c.getBoolean("special-arenen.matchball", true);
        arenaVoteSeconds = Math.max(5, c.getInt("zeiten.arena-wahl-sekunden", 20));
        ringStartSeconds = c.getInt("hud.feuerring-start", 35);
        ringEndSeconds = c.getInt("hud.feuerring-ende", 80);
    }

    /** Nummer des Drafts (1..6) vor dieser Runde oder 0, wenn kein Draft fällig ist. */
    public int draftNumber(int round) {
        int idx = draftRounds.indexOf(round);
        return idx < 0 ? 0 : idx + 1;
    }

    /** Gewichte der Seltenheiten für eine Draft-Nummer (1-basiert). */
    public int[] draftWeights(int draftNumber) {
        int i = Math.max(1, Math.min(6, draftNumber)) - 1;
        return draftTable[i];
    }


    /** Startleben je Modus (Solo-Training: leben.start). */
    public int lives(de.marc.arena.api.ArenaMode mode, boolean training) {
        if (training) return startLives;
        return mode == de.marc.arena.api.ArenaMode.DUO ? livesTeam : livesFfa;
    }

    /** Nach wie vielen Runden eine Niederlage 1 Leben mehr kostet. */
    public int lossStep(de.marc.arena.api.ArenaMode mode, boolean training) {
        if (training) return 2;
        return mode == de.marc.arena.api.ArenaMode.DUO ? lossStepTeam : lossStepFfa;
    }
}
