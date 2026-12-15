package de.marc.arena.game.ui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/** Basis für alle Inventar-Menüs. Klicks werden immer abgebrochen und an {@link #click} gereicht. */
public abstract class Menu implements InventoryHolder {

    protected final Player viewer;
    protected final Inventory inventory;

    protected Menu(Player viewer, int rows, Component title) {
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    @Override
    public @NotNull Inventory getInventory() { return inventory; }

    public Player viewer() { return viewer; }

    public abstract void render();

    public abstract void click(int slot, ClickType type);

    public void onClose() {}

    public void open() {
        render();
        viewer.openInventory(inventory);
    }

    /** Ist dieses Menü gerade beim Spieler offen? */
    public boolean isOpen() {
        return viewer.isOnline() && viewer.getOpenInventory().getTopInventory().getHolder() == this;
    }
}
