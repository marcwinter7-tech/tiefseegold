package de.marc.arena.game.ui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.Plugin;

import java.util.logging.Level;

/** Leitet Klicks in Menüs an die Menü-Klasse weiter und verhindert jedes Verschieben von Items. */
public final class MenuListener implements Listener {

    private final Plugin plugin;

    public MenuListener(Plugin plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.LOW)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        try {
            menu.click(e.getSlot(), e.getClick());
        } catch (Exception ex) {
            plugin.getLogger().log(Level.WARNING, "Fehler im Menü " + menu.getClass().getSimpleName(), ex);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Menu menu) {
            try { menu.onClose(); } catch (Exception ignored) {}
            // Animierte Menüs schicken laufend neue Titel. Ist einer unterwegs, während der Spieler schließt, geht
            // das Menü bei ihm als totes Fenster wieder auf – darum das Schließen einmal bestätigen.
            if (e.getPlayer() instanceof org.bukkit.entity.Player p && e.getReason() == InventoryCloseEvent.Reason.PLAYER)
                org.bukkit.Bukkit.getScheduler().runTask(org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(MenuListener.class), () -> {
                    if (p.isOnline() && p.getOpenInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING) p.closeInventory();
                });
        }
    }
}
