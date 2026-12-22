package de.marc.arena.game.command;

import de.marc.arena.api.ArenaInfo;
import de.marc.arena.api.ArenaInstance;
import de.marc.arena.api.ArenaMode;
import de.marc.arena.api.Mutation;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.ui.CatalogMenu;
import de.marc.arena.game.ui.TeamMenu;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /arena &lt;start|stop|teams|skip|lobby|build|tp|list|give|mutations|verlassen&gt; */
public final class ArenaCommand implements TabExecutor {

    private static final List<String> ADMIN = List.of("start", "solo", "admin", "stop", "teams", "skip", "lobby", "build", "tp", "list", "give", "item", "effekt", "event", "intro", "goldhaufen", "naechste", "draft", "karten", "neonstadt", "drachenzitadelle", "lobbywechsel");
    private static final List<String> PUBLIC = List.of("hilfe", "mutations", "verlassen", "pack");

    private final GameManager manager;

    public ArenaCommand(GameManager manager) { this.manager = manager; }

    /** Vorschau der Neon-Stadt (noch nicht im Spiel). */
    private static de.marc.arena.game.ui.NeonPreview neon;
    public static void stopPreview() { if (neon != null) neon.stop(); if (de.marc.arena.game.ui.CitadelPreview.get() != null) de.marc.arena.game.ui.CitadelPreview.get().stop(); }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) { help(sender); return true; }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (ADMIN.contains(sub) && !sender.hasPermission("arena.admin")) {
            sender.sendMessage(Text.msg("<red>Dafür fehlt dir die Berechtigung."));
            return true;
        }
        switch (sub) {
            case "start" -> {
                if (args.length < 2) { sender.sendMessage(Text.msg("<red>/arena start <2v2|ffa>")); return true; }
                String m = args[1].toLowerCase(Locale.ROOT);
                ArenaMode mode = m.equals("2v2") || m.equals("duo") || m.equals("team") ? ArenaMode.DUO
                        : m.equals("ffa") || m.equals("1v1v1v1") ? ArenaMode.FFA : null;
                if (mode == null) { sender.sendMessage(Text.msg("<red>Modus: 2v2 oder ffa")); return true; }
                manager.startMatch(sender, mode);
            }
            case "solo" -> {
                if (!(sender instanceof Player p)) return playerOnly(sender);
                String m = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "2v2";
                boolean team = m.equals("team") || (args.length > 2 && args[2].equalsIgnoreCase("team"));
                ArenaMode mode = m.equals("ffa") || m.equals("1v1v1v1") ? ArenaMode.FFA : ArenaMode.DUO;
                manager.startSolo(p, mode, team);
            }
            case "admin" -> {
                if (!(sender instanceof Player p)) return playerOnly(sender);
                new de.marc.arena.game.ui.AdminMenu(p, manager).open();
            }
            case "event" -> {
                Player p = sender instanceof Player q ? q : args.length > 2 ? Bukkit.getPlayerExact(args[2]) : null;
                if (p == null) return playerOnly(sender);
                if (args.length < 2) { sender.sendMessage(Text.msg("<red>/arena event <" + String.join("|", de.marc.arena.arena.event.ArenaEvent.META.keySet()) + ">")); return true; }
                var match = manager.match();
                sender.sendMessage(Text.msg(match == null ? "<red>Es läuft kein Match." : match.adminEvent(p, args[1].toLowerCase(Locale.ROOT))));
            }
            case "goldhaufen" -> {
                if (!(sender instanceof Player p)) return playerOnly(sender);
                var match = manager.match();
                sender.sendMessage(Text.msg(match == null ? "<red>Es läuft kein Match." : match.adminGoldPile(p)));
            }
            case "hilfe", "help" -> fullHelp(sender);
            case "stop" -> manager.stopMatch(sender);
            case "teams" -> {
                if (!(sender instanceof Player p)) return playerOnly(sender);
                if (manager.match() != null && !manager.match().isSandbox()) { sender.sendMessage(Text.msg("<red>Teams nur vor dem Start.")); return true; }
                new TeamMenu(p, manager).open();
            }
            case "skip" -> {
                if (manager.match() == null) { sender.sendMessage(Text.msg("<gray>Es läuft kein Match.")); return true; }
                sender.sendMessage(Text.msg("<yellow>" + manager.match().skip()));
            }
            case "lobby" -> {
                if (!manager.worldReady()) { sender.sendMessage(Text.msg("<red>Welt noch nicht bereit.")); return true; }
                if (manager.match() != null && !manager.match().isSandbox()) { sender.sendMessage(Text.msg("<red>Während eines Matches nicht möglich.")); return true; }
                for (Player p : Bukkit.getOnlinePlayers()) manager.bringToLobby(p);
                sender.sendMessage(Text.msg("<green>Alle sind in der Lobby."));
            }
            case "draft" -> {
                Player p = sender instanceof Player sp ? sp : (args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : null);
                if (p == null) { sender.sendMessage(Text.msg("<red>/arena draft <seltenheit> <spieler>")); return true; }
                de.marc.arena.api.Rarity r = null;
                if (args.length >= 2) {
                    String a = args[1].toLowerCase(java.util.Locale.ROOT);
                    for (de.marc.arena.api.Rarity x : de.marc.arena.api.Rarity.values())
                        if (x.name().equalsIgnoreCase(a) || x.displayName().equalsIgnoreCase(a)) r = x;
                    if (r == null) { sender.sendMessage(Text.msg("<red>Unbekannte Seltenheit.")); return true; }
                }
                var m = manager.match();
                var ap = m == null ? null : m.player(p);
                if (ap == null) { sender.sendMessage(Text.msg("<red>Nur in einem Match.")); return true; }
                if (!m.draft().force(ap, p, r)) sender.sendMessage(Text.msg("<red>Keine passenden Karten."));
            }
            case "karten" -> { if (sender instanceof Player p) CatalogMenu.openDraw(p, manager); }
            case "naechste", "next" -> {
                if (args.length < 2) { sender.sendMessage(Text.msg("<red>/arena naechste <id>")); return true; }
                boolean ok = manager.arenas().byId(args[1]) != null;
                if (ok) manager.admin().setForcedArena(manager.arenas().byId(args[1]).id());
                sender.sendMessage(Text.msg(ok ? "<green>Nächste Arena: <white>" + manager.arenas().byId(args[1]).displayName()
                        : "<red>Unbekannte Arena. <gray>/arena list"));
            }
            case "build" -> build(sender, args);
            case "intro" -> {   // Intro einer Special-Arena ansehen (/arena intro <id> [Spieler])
                Player t = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player p ? p : null;
                ArenaInfo a = args.length < 2 || !manager.worldReady() ? null : manager.arenas().byId(args[1]);
                if (t == null || a == null || !a.special()) { sender.sendMessage(Text.msg("<red>/arena intro <Special-Arena>")); return true; }
                de.marc.arena.game.ui.IntroPreview.play(manager, t, a);
            }
            case "drachenzitadelle", "zitadelle" -> {
                if (!(sender instanceof Player p)) return true;
                if (de.marc.arena.game.ui.CitadelPreview.get() != null) de.marc.arena.game.ui.CitadelPreview.get().open(p);
            }
            case "lobbywechsel" -> manager.switchLobbyNow();
            case "neonstadt" -> {
                if (!(sender instanceof Player p)) return true;
                if (neon == null) neon = new de.marc.arena.game.ui.NeonPreview(manager);
                neon.open(p);
            }
            case "tp" -> tp(sender, args);
            case "list" -> list(sender);
            case "effekt" -> {   // Cosmetic ansehen, ohne es auszuwählen (/arena effekt <id> [Spieler])
                Player t = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player p ? p : null;
                if (t == null || args.length < 2 || !de.marc.arena.game.cosmetic.CosmeticService.get().preview(t, args[1])) sender.sendMessage(Text.msg("<red>/arena effekt <Kill-, Sieg- oder Spur-ID>"));
            }
            case "item" -> {   // Admin/Test: Shop-Gegenstand ohne Gold geben (/arena item <Spieler> <id> [Stufe])
                Player t = args.length > 2 ? Bukkit.getPlayerExact(args[1]) : null;
                var m = manager.match();
                var ap = t == null || m == null ? null : m.player(t);
                var it = ap == null ? null : m.shop().catalog().get(args[2]);
                if (it == null) { sender.sendMessage(Text.msg("<red>/arena item <Spieler im Match> <Shop-ID> [Stufe/Anzahl]")); return true; }
                int n = args.length > 3 ? Integer.parseInt(args[3]) : 1;
                if (it.kind() == de.marc.arena.game.shop.ShopItem.Kind.TRACK) ap.loadout().setLevel(it.id(), Math.min(n, it.maxLevel()));
                else ap.loadout().setConsumable(it.id(), Math.min(n, it.maxCount()));
                if (m.isFighting(t)) m.loadouts().equip(ap, t);
                sender.sendMessage(Text.msg("<green>" + it.name() + " → " + t.getName()));
            }
            case "give" -> {
                if (args.length < 3) { sender.sendMessage(Text.msg("<red>/arena give <spieler> <mutation-id>")); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage(Text.msg("<red>Spieler nicht gefunden.")); return true; }
                manager.giveMutation(sender, target, args[2].toLowerCase(Locale.ROOT));
            }
            case "mutations", "katalog" -> {
                if (!(sender instanceof Player p)) {
                    for (Mutation m : manager.registry().all()) sender.sendMessage(m.rarity().displayName() + " | " + m.id() + " | " + m.name());
                    return true;
                }
                if (p.hasPermission("arena.admin")) new CatalogMenu(p, manager).open();
                else p.sendMessage(Text.msg("<gray>Deine Mutationen findest du im <light_purple>Museum</light_purple> unter der Lobby – die Treppe hinunter. <dark_gray>("
                        + manager.collection().count(p.getUniqueId()) + "/" + manager.registry().all().size() + " gesammelt)"));
            }
            case "verlassen", "leave" -> {
                if (!(sender instanceof Player p)) return playerOnly(sender);
                manager.leave(p);
            }
            case "pack", "resourcepack" -> {
                if (!(sender instanceof Player p)) return playerOnly(sender);
                pack(p, args);
            }
            default -> help(sender);
        }
        return true;
    }

    /** /arena pack [status] – Resource Pack (erneut) laden. */
    private void pack(Player p, String[] args) {
        de.marc.arena.game.pack.PackService pack = de.marc.arena.game.pack.PackService.get();
        if (pack == null || !pack.available()) {
            p.sendMessage(Text.msg("<red>Das Resource Pack ist auf diesem Server nicht verfügbar."));
            return;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("status")) {
            p.sendMessage(Text.msg("<gray>Resource Pack: <white>" + pack.statusText(p)
                    + (p.hasPermission("arena.admin") ? " <dark_gray>(" + pack.url() + ")" : "")));
            return;
        }
        if (!manager.inArenaWorld(p)) {
            p.sendMessage(Text.msg("<gray>Das Pack gibt es nur in der Arena – es wird beim Betreten automatisch geladen."));
            return;
        }
        pack.send(p);
        p.sendMessage(Text.msg("<gray>Resource Pack wird geschickt … <dark_gray>(Status: /arena pack status)"));
    }

    private void build(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { playerOnly(sender); return; }
        if (args.length < 2) { sender.sendMessage(Text.msg("<red>/arena build <id>")); return; }
        if (!manager.worldReady()) { sender.sendMessage(Text.msg("<red>Welt noch nicht bereit.")); return; }
        ArenaInfo info = manager.arenas().byId(args[1].toLowerCase(Locale.ROOT));
        if (info == null) { sender.sendMessage(Text.msg("<red>Unbekannte Arena. <gray>/arena list")); return; }
        sender.sendMessage(Text.msg("<yellow>Baue " + info.displayName() + " in Slot 4 …"));
        long start = System.currentTimeMillis();
        try {
            manager.arenas().prepare(3, info, inst -> {
                sender.sendMessage(Text.msg("<green>" + info.displayName() + " fertig (" + (System.currentTimeMillis() - start) / 1000.0 + " s)."));
                if (p.isOnline()) teleportInto(p, inst);
            });
        } catch (Exception e) {
            sender.sendMessage(Text.msg("<red>Fehler beim Bauen: " + e.getMessage()));
        }
    }

    private void teleportInto(Player p, ArenaInstance inst) {
        if (manager.match() == null || manager.match().player(p) == null) manager.snapshots().saveIfAbsent(p);
        Location loc;
        try {
            List<Location> spawns = inst.spawns(0, 2, 1);
            loc = spawns.isEmpty() ? inst.center().clone().add(0, 2, 0) : spawns.get(0);
        } catch (Exception e) {
            loc = inst.center().clone().add(0, 2, 0);
        }
        p.teleport(loc);
        // Vorschau mit Tageszeit und Wetter der Arena
        if (inst instanceof de.marc.arena.arena.SlotInstance si && (manager.match() == null || manager.match().player(p) == null)) si.applyAmbience(p);
    }

    private void tp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { playerOnly(sender); return; }
        if (args.length < 2) { sender.sendMessage(Text.msg("<red>/arena tp <id|lobby>")); return; }
        if (!manager.worldReady()) { sender.sendMessage(Text.msg("<red>Welt noch nicht bereit.")); return; }
        String id = args[1].toLowerCase(Locale.ROOT);
        if (id.equals("lobby")) {
            if (manager.match() == null || manager.match().player(p) == null) manager.snapshots().saveIfAbsent(p);
            p.teleport(manager.arenas().lobbySpawn());
            return;
        }
        for (int slot = 0; slot < 4; slot++) {
            ArenaInstance inst = manager.arenas().instance(slot);
            if (inst != null && inst.arena().id().equalsIgnoreCase(id)) {
                teleportInto(p, inst);
                sender.sendMessage(Text.msg("<green>Teleportiert zu " + inst.arena().displayName() + " (Slot " + (slot + 1) + ")."));
                return;
            }
        }
        sender.sendMessage(Text.msg("<yellow>Die Arena ist gerade nicht aufgebaut. <gray>Nutze /arena build " + id));
    }

    private void list(CommandSender sender) {
        if (!manager.worldReady()) { sender.sendMessage(Text.msg("<red>Welt noch nicht bereit.")); return; }
        sender.sendMessage(Text.msg("<gold><bold>Arenen</bold> <gray>(" + manager.arenas().arenas().size() + ")"));
        for (ArenaInfo a : manager.arenas().arenas()) {
            List<String> slots = new ArrayList<>();
            for (int s = 0; s < 4; s++) {
                ArenaInstance inst = manager.arenas().instance(s);
                if (inst != null && inst.arena().id().equals(a.id())) slots.add(String.valueOf(s + 1));
            }
            sender.sendMessage(Text.mm(" <yellow>" + a.id() + " <dark_gray>– <white>" + a.displayName() + " <gray>" + a.description()
                    + (slots.isEmpty() ? "" : " <green>[aufgebaut: Slot " + String.join(", ", slots) + "]")));
        }
        var match = manager.match();
        if (match != null && match.arena() != null) sender.sendMessage(Text.msg("Aktuelle Arena: <white>" + match.arena().displayName()));
        sender.sendMessage(Text.msg("<gray>Rotation: zufällig, jede Arena einmal, bevor sich eine wiederholt."));
    }

    private boolean playerOnly(CommandSender sender) {
        sender.sendMessage(Text.msg("<red>Nur für Spieler."));
        return true;
    }

    /** /arena hilfe: alle Befehle mit Kurzbeschreibung. */
    public static void fullHelp(CommandSender sender) {
        sender.sendMessage(Text.msg("<gold><bold>MutationsArena – alle Befehle</bold>"));
        String[][] admin = {
                {"/arena solo [2v2|ffa|team]", "Solo-Training gegen Trainingsgegner (team = alle Online-Spieler als Team)"},
                {"/arena admin", "Admin-Menü: Gold, Mutationen, Draft, Schalter, Gegner, Arena"},
                {"/arena start <2v2|ffa>", "Match mit allen Online-Spielern starten"},
                {"/arena stop", "Match, Training oder Testmodus beenden"},
                {"/arena teams", "Team-Einteilung für 2v2"},
                {"/arena skip", "aktuelle Phase überspringen"},
                {"/arena lobby", "alle in die Lobby holen"},
                {"/arena build <id>", "Arena in Slot 4 bauen und hinteleportieren"},
                {"/arena naechste <id>", "Diese Arena kommt in der nächsten Runde dran"},
                {"/arena tp <id|lobby>", "zu einer aufgebauten Arena oder in die Lobby"},
                {"/arena list", "Arenen und Rotation"},
                {"/arena effekt <id>", "Cosmetic ansehen, ohne es auszuwählen (Tab zeigt alle)"},
                {"/arena item <spieler> <id> [stufe]", "Shop-Gegenstand ohne Gold geben (zum Testen)"},
                {"/arena give <spieler> <id>", "Mutation geben (ohne Match: Testmodus)"},
        };
        String[][] all = {
                {"/arena hilfe", "diese Übersicht"},
                {"/arena mutations", "Wo du deine Mutationen findest (Admins: Katalog)"},
                {"/arena verlassen", "zurück zu altem Ort und Inventar"},
                {"/arena pack", "Resource Pack (neu) laden · /arena pack status"},
                {"/shop", "Shop (in der Vorbereitung)"},
                {"/draft", "Draft-Menü wieder öffnen"},
                {"/stats [spieler]", "Statistik und Hall of Fame"},
        };
        if (sender.hasPermission("arena.admin")) {
            sender.sendMessage(Text.mm(" <dark_red>Admin:"));
            for (String[] c : admin) sender.sendMessage(Text.mm("  <yellow>" + c[0] + " <dark_gray>– <gray>" + c[1]));
        }
        sender.sendMessage(Text.mm(" <green>Für alle:"));
        for (String[] c : all) sender.sendMessage(Text.mm("  <yellow>" + c[0] + " <dark_gray>– <gray>" + c[1]));
    }

    private void help(CommandSender sender) {
        sender.sendMessage(Text.msg("<gold><bold>MutationsArena</bold>"));
        if (sender.hasPermission("arena.admin")) {
            sender.sendMessage(Text.mm(" <yellow>/arena start <2v2|ffa> <gray>– Match starten"));
            sender.sendMessage(Text.mm(" <yellow>/arena stop <gray>– Match abbrechen"));
            sender.sendMessage(Text.mm(" <yellow>/arena teams <gray>– Team-Menü"));
            sender.sendMessage(Text.mm(" <yellow>/arena skip <gray>– Phase überspringen"));
            sender.sendMessage(Text.mm(" <yellow>/arena lobby <gray>– alle in die Lobby"));
            sender.sendMessage(Text.mm(" <yellow>/arena build <id> <gray>– Arena in Slot 4 bauen"));
            sender.sendMessage(Text.mm(" <yellow>/arena tp <id|lobby> <gray>– Teleport"));
            sender.sendMessage(Text.mm(" <yellow>/arena list <gray>– Arenen"));
            sender.sendMessage(Text.mm(" <yellow>/arena give <spieler> <id> <gray>– Mutation geben"));
        }
        sender.sendMessage(Text.mm(" <yellow>/arena mutations <gray>– Museum-Sammlung"));
        sender.sendMessage(Text.mm(" <yellow>/arena verlassen <gray>– zurück zum alten Ort/Inventar"));
        sender.sendMessage(Text.mm(" <yellow>/shop /draft /stats"));
        sender.sendMessage(Text.mm(" <gray>Alle Befehle: <yellow>/arena hilfe"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(PUBLIC);
            if (sender.hasPermission("arena.admin")) options.addAll(ADMIN);
        } else if (sender.hasPermission("arena.admin")) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (args.length == 2) {
                switch (sub) {
                    case "start" -> options.addAll(List.of("2v2", "ffa"));
                    case "solo" -> options.addAll(List.of("2v2", "ffa", "team"));
                    case "build", "tp", "naechste", "intro" -> {
                        if (manager.worldReady()) {
                            for (ArenaInfo a : manager.arenas().arenas()) options.add(a.id());
                            for (ArenaInfo a : manager.arenas().specials()) options.add(a.id());
                        }
                        if (sub.equals("tp")) options.add("lobby");
                    }
                    case "pack" -> options.add("status");
                    case "effekt" -> de.marc.arena.game.cosmetic.Cosmetics.ALL.stream().filter(c -> c.cat() != de.marc.arena.game.cosmetic.Cosmetics.Category.TITLE).forEach(c -> options.add(c.id()));
                    case "event" -> options.addAll(de.marc.arena.arena.event.ArenaEvent.META.keySet());
                    case "give" -> { for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName()); }
                    default -> {}
                }
            } else if (args.length == 3 && sub.equals("give")) {
                for (Mutation m : manager.registry().all()) options.add(m.id());
            }
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(last)) out.add(o);
        if (out.size() > 100) return out.subList(0, 100);
        return out;
    }
}
