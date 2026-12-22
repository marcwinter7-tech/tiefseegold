package de.marc.arena.game.listener;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.Keys;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.util.Items;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;

/** Schutz von Lobby und Arenen: Blöcke, Explosionen, Deko, Items. */
public final class ProtectionListener implements Listener {

    private final GameManager manager;

    public ProtectionListener(GameManager manager) { this.manager = manager; }

    /** Admin im Kreativmodus außerhalb eines Matches darf bauen. */
    private boolean builder(Player p) {
        Match m = manager.match();
        return p.getGameMode() == GameMode.CREATIVE && p.hasPermission("arena.admin") && (m == null || m.player(p) == null);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (!manager.inArenaWorld(e.getBlock().getLocation()) || builder(p)) return;
        Match match = manager.match();
        if (match != null && match.isFighting(p) && match.resources().isPlacedBlock(e.getBlock())) {
            match.resources().untrackBlock(e.getBlock());
            e.setDropItems(false);
            e.setExpToDrop(0);
            return;
        }
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (Items.tag(e.getItemInHand(), Keys.ABILITY) != null || Items.tag(e.getItemInHand(), Keys.LOBBY_ITEM) != null) {
            e.setCancelled(true);
            return;
        }
        if (!manager.inArenaWorld(e.getBlock().getLocation()) || builder(p)) return;
        Match match = manager.match();
        ArenaPlayer ap = match == null ? null : match.player(p);
        if (ap == null || !match.isFighting(p) || manager.inLobby(e.getBlock().getLocation())) {
            e.setCancelled(true);
            return;
        }
        Block b = e.getBlockPlaced();
        if (b.getType() == Material.TNT) {
            // TNT zündet sofort und zerstört keine Blöcke
            match.plugin().getServer().getScheduler().runTask(match.plugin(), () -> {
                if (b.getType() == Material.TNT) b.setType(Material.AIR, false);
                TNTPrimed tnt = b.getWorld().spawn(b.getLocation().add(0.5, 0, 0.5), TNTPrimed.class, t -> {
                    t.setSource(p);
                    t.setFuseTicks(40);
                    t.setPersistent(false);
                });
                match.resources().registerTemporary(tnt);
            });
            return;
        }
        match.resources().trackPlacedBlock(b);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent e) {
        if (manager.inArenaWorld(e.getBlock().getLocation()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent e) {
        if (manager.inArenaWorld(e.getLocation())) e.blockList().clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        if (manager.inArenaWorld(e.getBlock().getLocation())) e.blockList().clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onChangeBlock(EntityChangeBlockEvent e) {
        // Ackerboden zertrampeln u. Ä. verhindern; fallende Blöcke der Arena-/Mutations-Effekte erlauben
        if (manager.inArenaWorld(e.getBlock().getLocation()) && e.getEntity() instanceof Player p && !builder(p)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHanging(HangingBreakEvent e) {
        if (manager.inArenaWorld(e.getEntity().getLocation())) {
            if (e instanceof org.bukkit.event.hanging.HangingBreakByEntityEvent be && be.getRemover() instanceof Player p && builder(p)) return;
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (!manager.inArenaWorld(e.getRightClicked()) || builder(e.getPlayer())) return;
        if (e.getRightClicked() instanceof org.bukkit.entity.Hanging) e.setCancelled(true);
        if (Items.tag(e.getPlayer().getInventory().getItem(e.getHand()), Keys.ABILITY) != null) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent e) {
        if (manager.inArenaWorld(e.getRightClicked()) && !builder(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p)) {
            if (manager.inArenaWorld(e.getEntity())) e.setCancelled(true);
            return;
        }
        Match match = manager.match();
        if ((match != null && match.player(p) != null && !match.isSandbox()) || (manager.inArenaWorld(p) && !builder(p))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickupArrow(PlayerPickupArrowEvent e) {
        Match match = manager.match();
        if (match == null || match.player(e.getPlayer()) == null || match.isSandbox()) return;
        // Nur den eigenen Dreizack zurücknehmen
        if (e.getArrow() instanceof org.bukkit.entity.Trident t && t.getShooter() instanceof Player s
                && s.getUniqueId().equals(e.getPlayer().getUniqueId())) return;
        e.setCancelled(true);
    }

    // ---------------- Keine Errungenschaften/Rezept-Meldungen in der Arena-Welt ----------------

    @EventHandler(ignoreCancelled = true)
    public void onAdvancement(com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent e) {
        if (manager.inArenaWorld(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onRecipe(org.bukkit.event.player.PlayerRecipeDiscoverEvent e) {
        if (manager.inArenaWorld(e.getPlayer())) e.setCancelled(true);
    }

    /** Magma gehört in den Special-Arenen zur Kulisse und tut nicht weh. */
    @org.bukkit.event.EventHandler(priority = org.bukkit.event.EventPriority.LOWEST)
    public void onMagma(org.bukkit.event.entity.EntityDamageEvent e) {
        if (e.getCause() != org.bukkit.event.entity.EntityDamageEvent.DamageCause.HOT_FLOOR || !manager.worldReady()) return;
        var inst = manager.arenas().instanceAt(e.getEntity().getLocation());
        if (inst != null && inst.arena() != null && inst.arena().special()) e.setCancelled(true);
    }

    /** Während eines Intros bleibt die Kamera fest. */
    @org.bukkit.event.EventHandler
    public void onLeaveCamera(com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent e) {
        if (de.marc.arena.arena.spezial.SpecialScene.watching(e.getPlayer())) e.setCancelled(true);
    }
}
