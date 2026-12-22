package de.marc.arena.game.listener;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import de.marc.arena.api.StatType;
import de.marc.arena.game.GameManager;
import de.marc.arena.game.Keys;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.match.Phase;
import de.marc.arena.game.match.PlayerStates;
import de.marc.arena.game.mutation.AbilityService;
import de.marc.arena.game.shop.ShopMenu;
import de.marc.arena.game.ui.LobbyItems;
import de.marc.arena.game.ui.StatsMenu;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.Event;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Spieler-Ereignisse: Verbindung, Lobby-Items, Fähigkeiten, Einfrieren, Hunger, Heilung, Inventar. */
public final class PlayerListener implements Listener {

    private final GameManager manager;

    public PlayerListener(GameManager manager) { this.manager = manager; }

    // ---------------- Verbindung ----------------

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (manager.museum() != null) manager.museum().refresh(p);
        Match match = manager.match();
        if (match != null && match.player(p) != null) {
            match.onJoin(p);
            return;
        }
        if (manager.config().localJoinLobby && manager.worldReady() && match == null) {
            manager.bringToLobby(p);
            greet(p);
            return;
        }
        if (manager.inArenaWorld(p)) {
            de.marc.arena.game.combat.StatApplier.clearPluginModifiers(p);
            de.marc.arena.game.combat.OldPvp.disable(p);
            PlayerStates.lobby(p, manager.arenas(), true);
            LobbyItems.giveIdle(p);
            if (manager.snapshots().has(p)) p.sendMessage(Text.msg("<gray>Mit <white>/arena verlassen</white> kommst du zurück zu deinem alten Ort."));
        }
    }

    /** Kurze Begrüßung für den Lokaltest. */
    public static void greet(Player p) {
        p.sendMessage(Text.msg("<gold><bold>Willkommen in der MutationsArena!</bold>"));
        p.sendMessage(Text.mm(" <yellow>/arena solo <dark_gray>– <gray>allein gegen Trainingsgegner (ganzer Ablauf)"));
        p.sendMessage(Text.mm(" <yellow>/arena admin <dark_gray>– <gray>Admin-Werkzeuge (Gold, Mutationen, Gegner …)"));
        p.sendMessage(Text.mm(" <yellow>/arena mutations <dark_gray>– <gray>alle Mutationen ansehen"));
        p.sendMessage(Text.mm(" <yellow>/arena build <id> <dark_gray>– <gray>eine Arena anschauen"));
        p.sendMessage(Text.mm(" <gray>Alle Befehle: <yellow>/arena hilfe"));
    }

    @EventHandler
    public void onMuseumClick(org.bukkit.event.player.PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (!e.getRightClicked().getScoreboardTags().contains(de.marc.arena.game.ui.Museum.TAG)) return;
        e.setCancelled(true);
        de.marc.arena.game.ui.Museum.click(manager, e.getPlayer(), e.getRightClicked());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (de.marc.arena.game.cosmetic.CosmeticService.get() != null) de.marc.arena.game.cosmetic.CosmeticService.get().quit(e.getPlayer());
        Match match = manager.match();
        if (match != null) match.onQuit(e.getPlayer());
    }

    // ---------------- Interaktion ----------------

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() == EquipmentSlot.OFF_HAND) {
            if (Items.tag(e.getItem(), Keys.ABILITY) != null || Items.tag(e.getItem(), Keys.LOBBY_ITEM) != null) e.setCancelled(true);
            return;
        }
        Action a = e.getAction();
        boolean right = a == Action.RIGHT_CLICK_AIR || a == Action.RIGHT_CLICK_BLOCK;
        ItemStack item = e.getItem();
        Player p = e.getPlayer();
        Match match = manager.match();

        String ability = Items.tag(item, Keys.ABILITY);
        if (ability != null) {
            e.setUseItemInHand(Event.Result.DENY);
            e.setUseInteractedBlock(Event.Result.DENY);
            e.setCancelled(true);
            if (!right) return;
            ArenaPlayer ap = match == null ? null : match.player(p);
            if (ap != null) match.abilities().activate(ap, p, ability);
            return;
        }
        String lobby = Items.tag(item, Keys.LOBBY_ITEM);
        if (lobby != null) {
            e.setCancelled(true);
            if (right || a == Action.LEFT_CLICK_AIR) handleLobbyItem(p, lobby);
            return;
        }
        // Lobby: keine Block-Interaktionen (Türen, Truhen, Druckplatten …)
        if (e.getClickedBlock() != null && manager.inArenaWorld(p) && !isBuilder(p)) {
            if (a == Action.PHYSICAL || manager.inLobby(e.getClickedBlock().getLocation())
                    || (e.getClickedBlock().getType().isInteractable() && !e.getClickedBlock().getType().name().contains("CRAFTING"))) {
                e.setUseInteractedBlock(Event.Result.DENY);
                if (a == Action.PHYSICAL) e.setCancelled(true);
            }
        }
    }

    private boolean isBuilder(Player p) {
        return p.getGameMode() == GameMode.CREATIVE && p.hasPermission("arena.admin")
                && (manager.match() == null || manager.match().player(p) == null);
    }

    public void handleLobbyItem(Player p, String type) {
        Match match = manager.match();
        ArenaPlayer ap = match == null ? null : match.player(p);
        switch (type) {
            case LobbyItems.SHOP -> openShop(p);
            case LobbyItems.DRAFT -> { if (ap != null) match.openDraft(ap, p); }
            case LobbyItems.READY -> { if (ap != null) match.toggleReady(ap, p); }
            case LobbyItems.STATS -> new StatsMenu(p, manager).open();
            case LobbyItems.MUTATIONS -> { if (ap != null) new de.marc.arena.game.ui.MyMutationsMenu(p, ap).open(); }
            case LobbyItems.COSMETICS -> de.marc.arena.game.ui.PackCosmeticMenu.open(p);
            case LobbyItems.EXTRAS -> { if (de.marc.arena.game.MutationsArenaPlugin.extras() != null) de.marc.arena.game.MutationsArenaPlugin.extras().open(p); }
            case LobbyItems.PARKOUR -> de.marc.arena.game.ui.ParkourService.cancel(p);
            default -> {}
        }
    }

    public void openShop(Player p) {
        Match match = manager.match();
        ArenaPlayer ap = match == null ? null : match.player(p);
        if (match == null || match.isSandbox() || ap == null) {
            p.sendMessage(Text.msg("<red>Der Shop ist nur während eines Matches offen."));
            return;
        }
        String deny = match.shop().denyReason(ap);
        if (deny != null) {
            p.sendMessage(Text.msg("<red>" + deny));
            return;
        }
        if (de.marc.arena.game.pack.PackService.active(p)) new de.marc.arena.game.shop.PackShopMenu(p, ap, match.shop(), null).open();
        else new ShopMenu(p, ap, match.shop(), null).open();
    }

    // ---------------- Bewegung / Hooks ----------------

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Match match = manager.match();
        Player p = e.getPlayer();
        if (match != null && match.isFrozen(p)) {
            Location from = e.getFrom(), to = e.getTo();
            if (from.getX() != to.getX() || from.getZ() != to.getZ() || to.getY() > from.getY()) {
                Location back = from.clone();
                back.setYaw(to.getYaw());
                back.setPitch(to.getPitch());
                e.setTo(back);
            }
            return;
        }
        if (e.getFrom().getBlockY() == e.getTo().getBlockY() || !manager.worldReady()) return;
        // Aus dem Nichts unter der Lobby zurückholen (nicht für Kämpfer – die scheiden über voidY aus)
        if (p.getGameMode() == GameMode.SPECTATOR || p.getGameMode() == GameMode.CREATIVE || !manager.inArenaWorld(p)) return;
        if (match != null && match.isFighting(p)) return;
        Location lobby = manager.arenas().lobbySpawn();
        if (e.getTo().getY() < lobby.getY() - 40 && (manager.inLobby(e.getFrom()) || match == null || match.player(p) == null
                || match.phase() == Phase.PREPARATION || match.phase() == Phase.WAITING || match.phase() == Phase.ENDED)) {
            p.setFallDistance(0);
            p.teleport(lobby);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onJump(PlayerJumpEvent e) {
        Match match = manager.match();
        if (match == null) return;
        Player p = e.getPlayer();
        if (match.isFrozen(p)) { e.setCancelled(true); return; }
        ArenaPlayer ap = match.player(p);
        if (ap != null && match.isFighting(p)) match.hooks().jump(ap);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent e) {
        Match match = manager.match();
        if (match == null) return;
        ArenaPlayer ap = match.player(e.getPlayer());
        if (ap != null && match.isFighting(e.getPlayer())) match.hooks().sneak(ap, e.isSneaking());
    }

    // ---------------- Hunger / Heilung ----------------

    @EventHandler(ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Match match = manager.match();
        if (manager.inArenaWorld(p) || (match != null && match.player(p) != null)) {
            if (e.getFoodLevel() < p.getFoodLevel()) {
                e.setCancelled(true);
                p.setFoodLevel(20);
                p.setSaturation(5);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onRegain(EntityRegainHealthEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Match match = manager.match();
        if (match == null || match.player(p) == null) return;
        if (e.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED && !match.isSandbox()) {
            e.setCancelled(true); // keine natürliche Regeneration
            return;
        }
        if (match.context().isHealingBlocked(p)) { e.setCancelled(true); return; }
        double power = match.context().stats(p).get(StatType.HEALING_POWER);
        if (power != 0) e.setAmount(Math.max(0, e.getAmount() * (1 + power)));
    }

    // ---------------- Tod (falls doch ein echter Tod passiert) ----------------

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (!manager.inArenaWorld(e.getEntity())) return;
        e.setKeepInventory(true);
        e.getDrops().clear();
        e.setDroppedExp(0);
        e.setKeepLevel(true);
        e.deathMessage(null);
        Match match = manager.match();
        ArenaPlayer ap = match == null ? null : match.player(e.getEntity());
        if (ap != null && match.isFighting(e.getEntity())) {
            match.tracker().eliminate(ap, e.getEntity().getKiller(), null, "ist gestorben");
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Match match = manager.match();
        boolean inMatch = match != null && match.player(p) != null;
        if (!inMatch && !manager.inArenaWorld(p)) return;
        try { e.setRespawnLocation(manager.arenas().lobbySpawn()); } catch (Exception ignored) {}
        manager.plugin().getServer().getScheduler().runTaskLater(manager.plugin(), () -> {
            if (!p.isOnline()) return;
            if (inMatch && !match.finished()) match.onJoin(p);
            else { PlayerStates.lobby(p, manager.arenas(), false); LobbyItems.giveIdle(p); }
        }, 2L);
    }

    // ---------------- Inventar ----------------

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        Match match = manager.match();
        if ((match != null && match.player(p) != null) || (manager.inArenaWorld(p) && !isBuilder(p))) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (AbilityService.isAbilityItem(e.getMainHandItem()) || AbilityService.isAbilityItem(e.getOffHandItem())
                || Items.tag(e.getMainHandItem(), Keys.LOBBY_ITEM) != null || Items.tag(e.getOffHandItem(), Keys.LOBBY_ITEM) != null) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getView().getTopInventory().getHolder() instanceof de.marc.arena.game.ui.Menu) return; // MenuListener
        Match match = manager.match();
        ArenaPlayer ap = match == null ? null : match.player(p);
        ItemStack current = e.getCurrentItem(), cursor = e.getCursor();
        // Lobby-Items nie verschieben
        if (Items.tag(current, Keys.LOBBY_ITEM) != null || Items.tag(cursor, Keys.LOBBY_ITEM) != null
                || (e.getClick() == ClickType.NUMBER_KEY && Items.tag(p.getInventory().getItem(e.getHotbarButton()), Keys.LOBBY_ITEM) != null)) {
            e.setCancelled(true);
            return;
        }
        if (ap == null) return;
        boolean abilityInvolved = AbilityService.isAbilityItem(current) || AbilityService.isAbilityItem(cursor)
                || (e.getClick() == ClickType.NUMBER_KEY && AbilityService.isAbilityItem(p.getInventory().getItem(e.getHotbarButton())));
        if (!abilityInvolved) return;
        // Fähigkeits-Items: nur innerhalb des eigenen Inventars, nicht in Rüstungs-/Nebenhand-Slots oder fremde Inventare
        if (e.getClick() == ClickType.SWAP_OFFHAND || e.getClick() == ClickType.DROP || e.getClick() == ClickType.CONTROL_DROP
                || e.getSlotType() == InventoryType.SlotType.ARMOR || e.getSlot() == 40
                || e.getView().getTopInventory().getType() != InventoryType.CRAFTING
                || e.getSlotType() == InventoryType.SlotType.OUTSIDE || e.getSlotType() == InventoryType.SlotType.CRAFTING
                || e.getSlotType() == InventoryType.SlotType.RESULT) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        if (AbilityService.isAbilityItem(e.getOldCursor()) || Items.tag(e.getOldCursor(), Keys.LOBBY_ITEM) != null) {
            for (int raw : e.getRawSlots()) {
                if (raw < e.getView().getTopInventory().getSize() || raw == 45 || (raw >= 5 && raw <= 8)) {
                    e.setCancelled(true);
                    return;
                }
            }
        }
    }
}
