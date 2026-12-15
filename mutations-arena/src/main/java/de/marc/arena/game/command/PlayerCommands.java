package de.marc.arena.game.command;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.listener.PlayerListener;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.stats.HallOfFame;
import de.marc.arena.game.ui.StatsMenu;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** /shop, /draft, /stats [spieler] */
public final class PlayerCommands implements TabExecutor {

    private final GameManager manager;
    private final PlayerListener players;

    public PlayerCommands(GameManager manager, PlayerListener players) {
        this.manager = manager;
        this.players = players;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase();
        if (name.equals("stats")) return stats(sender, args);
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.msg("<red>Nur für Spieler."));
            return true;
        }
        if (name.equals("shop")) {
            players.openShop(p);
        } else if (name.equals("draft")) {
            Match match = manager.match();
            ArenaPlayer ap = match == null ? null : match.player(p);
            if (ap == null) p.sendMessage(Text.msg("<red>Du spielst in keinem Match mit."));
            else match.openDraft(ap, p);
        }
        return true;
    }

    private boolean stats(CommandSender sender, String[] args) {
        if (args.length == 0 && sender instanceof Player p) {
            new StatsMenu(p, manager).open();
        }
        HallOfFame.Entry e = null;
        String who;
        if (args.length > 0) {
            OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(args[0]);
            e = op == null ? null : manager.hallOfFame().get(op.getUniqueId());
            who = args[0];
        } else if (sender instanceof Player p) {
            e = manager.hallOfFame().get(p.getUniqueId());
            who = p.getName();
        } else {
            who = "?";
        }
        if (e == null) {
            if (args.length > 0 || !(sender instanceof Player)) sender.sendMessage(Text.msg("<gray>Keine Statistik für " + who + "."));
        } else {
            sender.sendMessage(Text.msg("<gold><bold>" + e.name() + "</bold> <gray>– " + e.wins() + " Siege in " + e.matches() + " Matches"));
            sender.sendMessage(Text.mm(" <gray>Kills <white>" + e.kills() + " <gray>· Tode <white>" + e.deaths() + " <gray>· K/D <white>" + Text.num(e.kd())
                    + " <gray>· Assists <white>" + e.assists()));
            sender.sendMessage(Text.mm(" <gray>Schaden <white>" + e.damage() + " <gray>· Gold <gold>" + e.gold()
                    + " <gray>· Legendär/Mythisch <gold>" + e.legendary() + "<gray>/<#ff2d55>" + e.mythic()));
        }
        List<HallOfFame.Entry> top = manager.hallOfFame().top(5);
        if (!top.isEmpty()) {
            sender.sendMessage(Text.msg("<gold>Hall of Fame:"));
            for (int i = 0; i < top.size(); i++) {
                HallOfFame.Entry t = top.get(i);
                sender.sendMessage(Text.mm(" <yellow>#" + (i + 1) + " <white>" + t.name() + " <gray>– " + t.wins() + " Siege, " + t.kills() + " Kills"));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (command.getName().equalsIgnoreCase("stats") && args.length == 1) {
            for (HallOfFame.Entry e : manager.hallOfFame().all()) if (e.name().toLowerCase().startsWith(args[0].toLowerCase())) out.add(e.name());
        }
        return out;
    }
}
